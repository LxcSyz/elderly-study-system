<template>
  <div class="admin-page">
    <h3 class="page-title">🔊 TTS 音频资源</h3>
    <p class="page-tip">课程朗读、简报收听生成的音频缓存文件（uploads/tts），可试听与删除。</p>

    <!-- 语音预热：把老人端全部朗读内容提前合成，老人一点即播 -->
    <div class="prewarm-card">
      <div class="prewarm-title">🚀 老人端语音一键预热</div>
      <p class="prewarm-desc">
        提前合成老人界面所有“听全文”内容：全部课程正文与简介、消息通知、陪伴话术、积分奖品。
        本地音色自动复用缓存；在线音色/方言<b>仅预热标准语速（1.0x）并启用 3 路并发</b>提速（慢速/快速按需生成）。已缓存条目会自动跳过。
      </p>
      <van-radio-group v-model="voiceMode" direction="horizontal" :disabled="progress.running" class="prewarm-modes">
        <van-radio name="default">系统默认音色（推荐）</van-radio>
        <van-radio name="local">全部本地音色（6 种）</van-radio>
        <van-radio name="dialects">常用方言（8 种，3 路并发）</van-radio>
        <van-radio name="all">全部音色（20 种）</van-radio>
      </van-radio-group>
      <div class="prewarm-actions">
        <van-button
          type="primary"
          size="small"
          :loading="progress.running"
          loading-text="预热进行中…"
          :disabled="progress.running"
          @click="startPrewarm"
        >{{ mainBtnText }}</van-button>
        <van-button
          v-if="progress.running"
          type="danger"
          size="small"
          plain
          @click="stopPrewarm"
        >停止预热</van-button>
        <van-tag v-if="progress.running" type="warning" plain>
          {{ progress.done }}/{{ progress.total }}
          <template v-if="progress.failed">，失败 {{ progress.failed }}</template>
        </van-tag>
        <van-tag v-else-if="progress.stopped" type="warning" plain>
          已中断 {{ progress.done }}/{{ progress.total }}，点击“继续预热”从中断点恢复，已生成的不会重复合成
        </van-tag>
        <van-tag v-else-if="progress.finishedAt" :type="progress.failed ? 'danger' : 'success'" plain>
          上次预热完成：{{ progress.done }} 项
          <template v-if="progress.failed">，失败 {{ progress.failed }}</template>
        </van-tag>
      </div>
      <van-progress
        v-if="progress.total"
        :percentage="progress.total ? Math.round((progress.done / progress.total) * 100) : 0"
        color="#f27a1a"
        stroke-width="8"
        :show-pivot="true"
      />
      <div v-if="progress.running && progress.currentLabel" class="prewarm-current">
        正在合成：{{ progress.currentLabel }}
      </div>
      <div v-if="progress.errors && progress.errors.length" class="prewarm-errors">
        <div v-for="(e, i) in progress.errors.slice(0, 5)" :key="i" class="err-line">⚠️ {{ e }}</div>
      </div>
    </div>

    <div class="upload-bar">
      <van-button size="small" type="primary" icon="plus" :loading="uploading" loading-text="上传中…" @click="pickFile">上传音频素材</van-button>
      <span class="upload-tip">支持 mp3 / wav，≤20MB</span>
      <input ref="fileInput" type="file" accept=".mp3,.wav,audio/mpeg,audio/wav" style="display:none" @change="onFileChange" />
    </div>

    <div v-for="f in list" :key="f.filename" class="admin-course-card">
      <div class="course-line">
        <span class="c-title text-file">🎵 {{ f.filename }}</span>
      </div>
      <div class="c-line">大小：{{ formatSize(f.size) }}　生成时间：{{ fmt(f.modifiedTime) }}</div>
      <audio class="audio-preview" :src="mediaUrl(f.url)" controls preload="none"></audio>
      <div class="user-actions">
        <van-button size="small" type="danger" plain @click="remove(f)">删除音频</van-button>
      </div>
    </div>

    <van-empty v-if="loaded && !list.length" description="暂无音频文件" image-size="90" />

    <van-pagination
      v-model="page"
      :total-items="total"
      :items-per-page="20"
      @change="load"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, onBeforeUnmount, ref, computed } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import { getTtsAudioPage, deleteTtsAudio, uploadTtsAudio } from '../../api/ttsAudio'
import { startTtsPrewarm, getTtsPrewarmProgress, stopTtsPrewarm } from '../../api/tts'
import { mediaUrl } from '../../utils/api-base'

const list = ref([])
const total = ref(0)
const page = ref(1)
const loaded = ref(false)

// ===== 语音预热 =====
const voiceMode = ref('default')
const progress = ref({ running: false, stopped: false, total: 0, done: 0, failed: 0, currentLabel: '', finishedAt: '', errors: [] })
let pollTimer = null
let observedRunning = false

const stopPolling = () => {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

const refreshProgress = async () => {
  try {
    const res = await getTtsPrewarmProgress()
    progress.value = res.data || progress.value
    if (progress.value.running) {
      observedRunning = true
      if (!pollTimer) pollTimer = setInterval(refreshProgress, 3000)
    } else {
      stopPolling()
      // 仅在本次打开页面观察到任务结束时提示，避免每次进页面都弹
      if (observedRunning && progress.value.finishedAt) {
        observedRunning = false
        if (!progress.value.stopped) {
          load()
          showToast(progress.value.failed
            ? `预热完成，${progress.value.failed} 项失败（多为在线音色网络问题）`
            : '预热完成，老人端语音已可秒播')
        }
      }
    }
  } catch (e) { /* 拦截器已提示 */ }
}

const startPrewarm = async () => {
  const tip = voiceMode.value === 'all'
    ? '将合成 6 种本地音色 + 14 种在线音色（在线音色仅预热标准语速并启用 3 路并发），需联网，耗时较长。确定开始？'
    : voiceMode.value === 'dialects'
      ? '将按东北/陕西/粤语/台湾共 8 种方言预热标准语速（1.0x，3 路并发提速），已缓存条目自动跳过。确定开始？'
      : voiceMode.value === 'local'
        ? '将按 6 种本地普通话音色合成全部内容（离线生成，每音色一版），已缓存条目自动跳过。确定开始？'
        : '将按系统默认音色提前合成老人端全部朗读内容。确定开始？'
  try {
    await showConfirmDialog({ title: '开始语音预热', message: tip })
  } catch { return }
  try {
    await startTtsPrewarm(voiceMode.value)
    showToast('预热已开始，可离开本页，后台自动完成')
    refreshProgress()
  } catch (e) { /* 拦截器已提示 */ }
}

// 主按钮文案：进行中 / 继续预热 / 开始预热
const mainBtnText = computed(() => {
  if (progress.value.running) return '预热进行中…'
  if (progress.value.stopped) return '继续预热'
  return '开始预热'
})

// 中断预热：已生成缓存保留，下次继续时自动跳过已完成项
const stopPrewarm = async () => {
  try {
    await showConfirmDialog({ title: '停止预热', message: '确定停止当前预热吗？已生成的音频会保留，下次可从中断点继续，不会重复合成。' })
  } catch { return }
  try {
    await stopTtsPrewarm()
    showToast('已停止，已生成的音频缓存已保留')
    refreshProgress()
  } catch (e) { /* 拦截器已提示 */ }
}

const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 19) : '-')
const formatSize = (n) => {
  const size = Number(n || 0)
  if (size < 1024) return `${size} B`
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(2)} MB`
}

const load = async () => {
  try {
    const res = await getTtsAudioPage({ page: page.value, size: 20 })
    list.value = res.data?.records || []
    total.value = Number(res.data?.total || 0)
  } catch (e) { /* 拦截器已提示 */ }
  loaded.value = true
}

const remove = async (f) => {
  try {
    await showConfirmDialog({ title: '删除音频', message: `确定删除 ${f.filename} 吗？删除后相关朗读需重新生成。` })
  } catch { return }
  try {
    await deleteTtsAudio(f.filename)
    showToast('删除成功')
    load()
  } catch (e) { /* 拦截器已提示 */ }
}

// ===== 上传音频素材 =====
const fileInput = ref(null)
const uploading = ref(false)

const pickFile = () => fileInput.value?.click()

const onFileChange = async (e) => {
  const file = e.target.files?.[0]
  e.target.value = ''
  if (!file) return
  if (!/\.(mp3|wav)$/i.test(file.name)) {
    showToast('仅支持 mp3 / wav 格式')
    return
  }
  uploading.value = true
  try {
    await uploadTtsAudio(file)
    showToast('上传成功')
    page.value = 1
    load()
  } catch (err) { /* 拦截器已提示 */ } finally {
    uploading.value = false
  }
}

onMounted(() => {
  load()
  refreshProgress()
})

onBeforeUnmount(stopPolling)
</script>

<style scoped>
.page-tip {
  color: #999;
  font-size: 14px;
  margin: 0 0 12px;
}
.prewarm-card {
  background: linear-gradient(135deg, #fff7ef, #ffedd9);
  border: 1px solid #ffd9ad;
  border-radius: 14px;
  padding: 14px 16px;
  margin-bottom: 14px;
}
.prewarm-title {
  font-size: 16px;
  font-weight: 700;
  color: #8a4b0d;
  margin-bottom: 6px;
}
.prewarm-desc {
  font-size: 13px;
  color: #9a6a33;
  line-height: 1.6;
  margin: 0 0 10px;
}
.prewarm-modes {
  margin-bottom: 10px;
  row-gap: 6px;
}
.prewarm-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}
.prewarm-current {
  margin-top: 8px;
  font-size: 12px;
  color: #b06a1c;
  word-break: break-all;
}
.prewarm-errors {
  margin-top: 8px;
}
.err-line {
  font-size: 12px;
  color: #c4561e;
  line-height: 1.6;
  word-break: break-all;
}
.text-file {
  font-size: 14px;
  word-break: break-all;
}
.upload-bar {
  display: flex;
  align-items: center;
  gap: 10px;
  margin: 4px 0 14px;
}
.upload-tip {
  font-size: 12px;
  color: #999;
}
.audio-preview {
  width: 100%;
  height: 38px;
  margin: 8px 0;
}
</style>
