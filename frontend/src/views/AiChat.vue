<template>
  <div class="chat-page">
    <van-nav-bar title="🤖 AI 智能问答" />

    <!-- 聊天气泡列表 -->
    <div class="chat-list" ref="listRef">
      <div v-for="(m, i) in messages" :key="i" class="msg-row" :class="m.role">
        <div class="msg-avatar">{{ m.role === 'user' ? '🧓' : '🤖' }}</div>
        <div class="msg-bubble">
          <div v-if="m.role === 'ai' && m.source === 'FAQ'" class="official-badge">✅ 工作人员已核实</div>
          <div class="msg-text">{{ m.content }}</div>
          <!-- 答案气泡旁：朗读按钮（按需生成，避免历史消息批量预热） -->
          <TtsPlayer v-if="m.role === 'ai' && !m.thinking" :text="m.content" :prefetch="false" />
        </div>
      </div>
    </div>

    <!-- 常用问题快捷按钮 -->
    <div class="quick-bar">
      <van-button
        v-for="q in quickQuestions"
        :key="q"
        size="small"
        round
        plain
        type="primary"
        @click="send(q)"
      >
        {{ q }}
      </van-button>
    </div>

    <!-- 语音输入提示：系统识别或录音上传 -->
    <van-overlay :show="listening || recording || recognizing" class="voice-overlay" @click="cancelVoice">
      <div class="voice-box" @click.stop>
        <div class="voice-wave">🎤</div>
        <div class="voice-tip">{{ voiceTip }}</div>
        <van-loading v-if="recognizing" type="spinner" color="#16a34a" />
        <div class="voice-box-actions">
          <van-button v-if="!recognizing" round type="primary" @click="stopVoice">说完了</van-button>
          <van-button round plain type="default" @click="cancelVoice">取消</van-button>
        </div>
      </div>
    </van-overlay>

    <!-- 输入框 + 语音 + 发送 -->
    <div class="chat-input-bar">
      <van-field
        v-model="input"
        type="textarea"
        rows="1"
        :autosize="{ maxHeight: 140, minHeight: 28 }"
        placeholder="可以打字，也可以点话筒直接问"
        clearable
        @keyup.enter.exact.prevent="send()"
      />
      <van-button
        class="voice-btn"
        :type="listening || recording ? 'danger' : 'default'"
        :loading="recognizing"
        size="large"
        icon="service-o"
        aria-label="语音输入"
        @click="toggleVoice"
      />
      <van-button class="send-btn" type="primary" size="large" @click="send()">发送</van-button>
    </div>

    <van-tabbar v-show="!keyboardOpen" route :fixed="false" safe-area-inset-bottom>
      <van-tabbar-item replace to="/home" icon="home-o">首页</van-tabbar-item>
      <van-tabbar-item replace to="/courses" icon="bookmark-o">课程</van-tabbar-item>
      <van-tabbar-item replace to="/ai" icon="chat-o">AI问答</van-tabbar-item>
      <van-tabbar-item replace to="/mine" icon="user-o">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { showToast } from 'vant'
import { Capacitor } from '@capacitor/core'
import { SpeechRecognition } from '@capacitor-community/speech-recognition'
import { aiChat } from '../api/ai'
import { transcribeAudio } from '../api/asr'
import { startVoiceRecording, toWav16k } from '../utils/audioRecorder'
import type { VoiceRecorder } from '../utils/audioRecorder'
import TtsPlayer from '../components/TtsPlayer.vue'

const input = ref('')
const sending = ref(false)
const listRef = ref(null)
const keyboardOpen = ref(false)
let baseViewportHeight = typeof window !== 'undefined' ? window.innerHeight : 0

const updateKeyboardState = () => {
  const currentH = window.visualViewport?.height || window.innerHeight
  if (currentH > baseViewportHeight) baseViewportHeight = currentH
  keyboardOpen.value = baseViewportHeight - currentH > 120
}

onMounted(() => {
  baseViewportHeight = window.visualViewport?.height || window.innerHeight
  window.addEventListener('resize', updateKeyboardState)
  window.visualViewport?.addEventListener('resize', updateKeyboardState)
})

// ---------- 语音输入：系统识别优先，失败时录音上传本地 FunASR ----------
const listening = ref(false)     // 系统识别中
const recording = ref(false)     // 录音兜底中
const recognizing = ref(false)   // 上传识别中
let webRecognition = null
let nativeListener = null
let nativeStateListener = null
let recorder: VoiceRecorder | null = null
let nativeText = ''
let voiceSession = 0
let asrAbortController: AbortController | null = null

const cleanupNativeListeners = async () => {
  const l1 = nativeListener
  const l2 = nativeStateListener
  nativeListener = null
  nativeStateListener = null
  if (l1) await l1.remove().catch(() => {})
  if (l2) await l2.remove().catch(() => {})
}

const stopNativePluginSafe = () =>
  Promise.race([
    SpeechRecognition.stop().catch(() => {}),
    new Promise((resolve) => setTimeout(resolve, 800))
  ])

const voiceTip = computed(() => {
  if (recognizing.value) return '正在识别您说的话…'
  if (recording.value) return '请说话，说完点「说完了」'
  return '正在听您说话，请说出问题…'
})

const webSpeechSupported = () => !!(window.SpeechRecognition || window.webkitSpeechRecognition)

// 网页端：浏览器自带识别
const startWeb = () => {
  const SR = window.SpeechRecognition || window.webkitSpeechRecognition
  if (!SR) { startFallback(); return }
  webRecognition = new SR()
  webRecognition.lang = 'zh-CN'
  webRecognition.interimResults = true
  webRecognition.continuous = false
  webRecognition.maxAlternatives = 1
  const baseText = input.value
  webRecognition.onresult = (event) => {
    let text = ''
    for (let i = 0; i < event.results.length; i++) {
      text += event.results[i][0].transcript
    }
    input.value = baseText + text
  }
  webRecognition.onerror = (e) => {
    listening.value = false
    if (activeSpeechMode === 'web') activeSpeechMode = null
    if (e.error === 'not-allowed' || e.error === 'service-not-allowed') {
      showToast('请在系统设置中允许麦克风权限')
    } else if (e.error === 'no-speech') {
      showToast('没有听到声音，请再试一次')
    } else {
      startFallback()
    }
  }
  webRecognition.onend = () => {
    listening.value = false
    if (activeSpeechMode === 'web') activeSpeechMode = null
  }
  try {
    webRecognition.start()
    activeSpeechMode = 'web'
    listening.value = true
  } catch (e) {
    activeSpeechMode = null
    startFallback()
  }
}

let activeSpeechMode: 'native' | 'web' | null = null

// App 端：优先调用手机系统识别
const startNative = async () => {
  const sid = ++voiceSession
  const { available } = await SpeechRecognition.available()
  if (sid !== voiceSession) return
  if (!available) { await startFallback(); return }
  const perm = await SpeechRecognition.requestPermissions()
  if (sid !== voiceSession) return
  if (perm.speechRecognition !== 'granted') {
    showToast('请在系统设置中允许麦克风权限')
    return
  }
  nativeText = ''
  nativeListener = await SpeechRecognition.addListener('partialResults', (data) => {
    if (sid !== voiceSession) return
    const text = data.matches?.[0]?.trim()
    if (text) {
      nativeText = text
      input.value = text
    }
  })
  // 系统识别静音后会自动结束，此时自动收尾并发送
  nativeStateListener = await SpeechRecognition.addListener('listeningState', (data) => {
    if (sid === voiceSession && data.status === 'stopped' && listening.value) {
      setTimeout(() => {
        if (sid === voiceSession && listening.value) finishNative(false)
      }, 300)
    }
  })
  if (sid !== voiceSession) {
    await cleanupNativeListeners()
    return
  }
  activeSpeechMode = 'native'
  listening.value = true
  try {
    await SpeechRecognition.start({
      language: 'zh-CN',
      maxResults: 3,
      partialResults: true,
      popup: false
    })
  } catch (e) {
    if (sid === voiceSession) {
      activeSpeechMode = null
      listening.value = false
    }
    await cleanupNativeListeners()
    throw e
  }
}

const finishNative = async (needStop = true) => {
  if (!listening.value) return
  const sid = voiceSession
  // 立即收起弹窗状态，防止原生 stop() 阻塞导致界面卡死无法关闭
  activeSpeechMode = null
  listening.value = false
  if (needStop) {
    await stopNativePluginSafe()
  }
  await new Promise((resolve) => setTimeout(resolve, 250))
  await cleanupNativeListeners()
  if (sid !== voiceSession) return
  const text = (nativeText || input.value).trim()
  if (text) {
    input.value = text
    showToast('已填入输入框，可检查后点击发送')
  } else {
    showToast('没有听清，请再说一遍')
  }
}

const stopNative = () => finishNative(true)

// 兜底：录音后上传后端识别，任何安卓手机都能用
const startFallback = async () => {
  try {
    if (Capacitor.isNativePlatform()) {
      try {
        await SpeechRecognition.requestPermissions()
      } catch (e) { /* 插件不可用时忽略，继续尝试录音 */ }
    }
    recorder = await startVoiceRecording()
    recording.value = true
  } catch (e) {
    showToast('当前设备无法录音，请直接打字')
  }
}

const stopFallback = async () => {
  const current = recorder
  if (!current) return
  const sid = voiceSession
  recorder = null
  recording.value = false
  recognizing.value = true
  asrAbortController?.abort()
  asrAbortController = new AbortController()
  try {
    const raw = await current.stop()
    if (sid !== voiceSession) return
    if (raw.size < 800) throw new Error('录音太短')
    const wav = await toWav16k(raw)
    if (sid !== voiceSession) return
    const res = await transcribeAudio(wav, { signal: asrAbortController.signal })
    if (sid !== voiceSession) return
    const text = (res.data?.text || '').trim()
    if (!text) {
      showToast('没有听清，请再说一遍')
      return
    }
    input.value = text
    showToast('已填入输入框，可检查后点击发送')
  } catch (e) {
    if (sid !== voiceSession) return
    showToast('语音识别暂时不可用，请直接打字')
  } finally {
    if (sid === voiceSession) {
      recognizing.value = false
      asrAbortController = null
    }
  }
}

const stopWeb = () => {
  if (!webRecognition) return
  try {
    webRecognition.stop()
  } catch (e) { /* 忽略重复停止 */ }
  activeSpeechMode = null
  listening.value = false
  if (input.value.trim()) showToast('已填入输入框，可检查后点击发送')
}

const toggleVoice = () => {
  if (recognizing.value) return
  if (listening.value) {
    if (activeSpeechMode === 'web') stopWeb()
    else stopNative()
    return
  }
  if (recording.value) { stopFallback(); return }
  if (Capacitor.isNativePlatform()) {
    // 国内安卓系统原生识别常因连不上 Google 服务超时，App 端直接走本地录音 + 后端 FunASR
    startFallback()
  } else if (webSpeechSupported()) {
    startWeb()
  } else {
    startFallback()
  }
}

const stopVoice = () => {
  if (recognizing.value) return
  if (listening.value) {
    if (activeSpeechMode === 'web') stopWeb()
    else stopNative()
  } else if (recording.value) stopFallback()
  else if (webRecognition) stopWeb()
}

/** 随时立即取消/关闭语音输入（含识别等待中） */
const cancelVoice = () => {
  voiceSession++
  const wasNative = activeSpeechMode === 'native' || listening.value
  activeSpeechMode = null
  listening.value = false
  recording.value = false
  recognizing.value = false
  nativeText = ''
  if (asrAbortController) {
    asrAbortController.abort()
    asrAbortController = null
  }
  if (webRecognition) {
    try { webRecognition.abort() } catch (e) { /* 忽略 */ }
    webRecognition = null
  }
  if (recorder) {
    recorder.cancel()
    recorder = null
  }
  cleanupNativeListeners()
  if (wasNative && Capacitor.isNativePlatform()) {
    SpeechRecognition.stop().catch(() => {})
  }
}

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateKeyboardState)
  window.visualViewport?.removeEventListener('resize', updateKeyboardState)
  cancelVoice()
})

const quickQuestions = [
  '怎么用手机挂号',
  '如何防范电信诈骗',
  '怎么用手机缴水电费',
  '手机字体怎么调大'
]

const messages = ref([
  { role: 'ai', content: '您好！我是您的智能学习助手，手机使用方面的问题都可以问我。' }
])

const scrollBottom = () => {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

const send = async (text) => {
  const q = (text !== undefined ? text : input.value).trim()
  if (!q || sending.value) return
  sending.value = true
  input.value = ''
  messages.value.push({ role: 'user', content: q })
  messages.value.push({ role: 'ai', content: '正在思考…', thinking: true })
  scrollBottom()
  try {
    const res = await aiChat({ question: q })
    const data = res.data || {}
    const answer =
      data.reply ||
      data.content ||
      data.answer ||
      data.message ||
      (typeof data === 'string' ? data : '') ||
      '抱歉，AI 没有理解您的问题，请换个说法试试。'
    messages.value[messages.value.length - 1] = { role: 'ai', content: answer, source: data.source }
  } catch (e) {
    messages.value[messages.value.length - 1] = {
      role: 'ai',
      content: '抱歉，AI 服务暂时不可用，请稍后再试。'
    }
  } finally {
    sending.value = false
    scrollBottom()
  }
}
</script>

<style scoped>
.chat-input-bar {
  display: flex;
  align-items: center;
  gap: 8px;
}
.voice-btn {
  flex-shrink: 0;
}
.send-btn {
  flex-shrink: 0;
}
.voice-overlay {
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 2000;
}
.voice-box {
  background: #fff;
  border-radius: 20px;
  padding: 34px 42px;
  text-align: center;
}
.voice-wave {
  font-size: 64px;
  animation: pulse 1s ease-in-out infinite;
}
.voice-tip {
  font-size: 18px;
  color: #444;
  margin: 14px 0 22px;
}
.voice-box-actions {
  display: flex;
  justify-content: center;
  gap: 12px;
  margin-top: 16px;
}
@keyframes pulse {
  0%, 100% { transform: scale(1); }
  50% { transform: scale(1.18); }
}
.official-badge {
  display: inline-block;
  font-size: 13px;
  font-weight: 600;
  color: #fff;
  background: linear-gradient(90deg, #2ea043, #22c55e);
  border-radius: 10px 10px 10px 2px;
  padding: 3px 10px;
  margin-bottom: 8px;
}
</style>
