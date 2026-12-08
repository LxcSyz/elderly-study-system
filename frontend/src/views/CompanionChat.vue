<template>
  <div class="warm-chat-page">
    <van-nav-bar title="和小暖聊聊天" left-arrow @click-left="router.back()" />

    <div ref="listRef" class="chat-list">
      <div v-for="(m, i) in messages" :key="i" class="msg-row" :class="m.role">
        <div class="msg-avatar">{{ m.role === 'user' ? '🧓' : '👵' }}</div>
        <div class="msg-bubble">
          <div class="msg-text">{{ m.content }}</div>
          <TtsPlayer
            v-if="m.role === 'ai' && !m.thinking && i === messages.length - 1"
            :text="m.content"
          />
        </div>
      </div>
    </div>

    <div class="quick-bar">
      <van-button
        v-for="q in quickTopics"
        :key="q"
        size="small"
        round
        plain
        type="primary"
        @click="send(q)"
      >{{ q }}</van-button>
    </div>

    <div class="chat-input-bar">
      <van-field
        v-model="input"
        placeholder="您想聊点什么？"
        clearable
        @keyup.enter="send()"
      />
      <van-button class="send-btn" type="primary" size="large" :loading="sending" @click="send()">
        发送
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { useRouter } from 'vue-router'
import { chatCompanion } from '../api/companion'
import type { CompanionChatHistory } from '../api/companion'
import TtsPlayer from '../components/TtsPlayer.vue'

interface ChatMessage {
  role: 'user' | 'ai'
  content: string
  thinking?: boolean
}

const router = useRouter()
const input = ref('')
const sending = ref(false)
const listRef = ref<HTMLElement | null>(null)
const messages = ref<ChatMessage[]>([
  { role: 'ai', content: '您好呀，我是小暖，今天想和我聊点什么？' }
])
const quickTopics = ['今天心情有点闷', '想孩子了', '怎么用手机挂号', '怎么防诈骗']

const scrollBottom = () => {
  nextTick(() => {
    const el = listRef.value
    if (el) el.scrollTop = el.scrollHeight
  })
}

const send = async (text?: string) => {
  const q = (text ?? input.value).trim()
  if (!q || sending.value) return
  sending.value = true
  input.value = ''
  // 历史不含正在思考的气泡，最多带 8 条给后端
  const history: CompanionChatHistory[] = messages.value
    .filter((m) => !m.thinking)
    .slice(-8)
    .map((m) => ({ role: m.role, content: m.content }))
  messages.value.push({ role: 'user', content: q })
  messages.value.push({ role: 'ai', content: '小暖正在想…', thinking: true })
  scrollBottom()
  try {
    const res = await chatCompanion({ message: q, history })
    messages.value[messages.value.length - 1] = {
      role: 'ai',
      content: res.data?.answer || '孩子，我在这儿呢，您慢慢说。'
    }
  } catch (e) {
    messages.value[messages.value.length - 1] = {
      role: 'ai',
      content: '网络好像不太顺畅，您稍等一下再和我说说，好吗？'
    }
  } finally {
    sending.value = false
    scrollBottom()
  }
}
</script>

<style scoped>
.warm-chat-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
  background: #f5f7f6;
}
.msg-text {
  white-space: pre-wrap;
}
.msg-bubble :deep(.tts-player) {
  margin-top: 8px;
}
</style>
