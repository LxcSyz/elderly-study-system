<template>
  <div class="study-page">
    <van-nav-bar title="学习课程" left-arrow @click-left="router.back()" />

    <!-- 顶部标题 + 学习进度条 -->
    <div class="study-header">
      <h3 class="page-title">{{ course.title || '课程学习' }}</h3>
      <div class="progress-row">
        <span class="progress-label">学习进度</span>
        <van-progress class="progress-bar" :percentage="Math.round(progress)" color="#16a34a" stroke-width="10" :show-pivot="false" />
        <span class="progress-num">{{ Math.round(progress) }}%</span>
      </div>
    </div>

    <!-- 视频（播放时自动吸顶，未播放/暂停时随页面划走，也可一键收起） -->
    <div
      v-if="course.videoUrl"
      class="video-stage"
      :class="{ 'is-sticky': videoSticky && !videoCollapsed && !videoFullscreen }"
    >
      <div
        v-show="!videoCollapsed"
        ref="videoWrapRef"
        class="video-wrap"
        :class="{ 'is-fullscreen': videoFullscreen }"
      >
        <iframe
          v-if="isBiliUrl(course.videoUrl)"
          ref="biliFrameRef"
          class="course-video bili-embed"
          :src="biliEmbedUrl(course.videoUrl)"
          scrolling="no"
          frameborder="no"
          allowfullscreen="true"
          webkitallowfullscreen="true"
          mozallowfullscreen="true"
          allow="autoplay; encrypted-media; fullscreen *;"
        ></iframe>
        <video
          v-else
          ref="videoRef"
          class="course-video"
          :src="mediaUrl(course.videoUrl)"
          controls
          playsinline
          preload="metadata"
          @timeupdate="onTimeUpdate"
          @playing="onVideoPlaying"
          @pause="onVideoPaused"
          @waiting="studyClock.setPlaying(false)"
          @seeking="studyClock.setPlaying(false)"
          @ended="onVideoEnd"
        ></video>
        <button
          v-if="videoFullscreen"
          type="button"
          class="video-fs-exit"
          @click="toggleVideoFullscreen"
        >
          ✕ 退出全屏
        </button>
      </div>
      <div class="video-toolbar">
        <van-button
          v-if="videoCollapsed"
          size="small"
          round
          plain
          type="primary"
          @click="videoCollapsed = false"
        >
          ▶ 展开课程视频
        </van-button>
        <template v-else>
          <van-button
            size="small"
            round
            plain
            :type="videoSticky ? 'warning' : 'default'"
            @click="toggleVideoSticky"
          >
            {{ videoSticky ? '取消固定（可划走）' : '📌 固定视频' }}
          </van-button>
          <van-button size="small" round plain type="default" @click="collapseVideo">
            收起视频
          </van-button>
          <van-button size="small" round plain type="primary" @click="toggleVideoFullscreen">
            ⛶ 横屏全屏
          </van-button>
        </template>
      </div>
    </div>

    <!-- 图文内容（整页自然滚动学习；视频未播放时可顺滑划走） -->
    <div class="content-wrap" ref="contentRef" @pointerdown="studyClock.read()" @keydown="studyClock.read()">
      <div class="tts-row">
        <TtsPlayer v-if="listenText" :text="listenText" />
      </div>
      <div class="reader-tools">
        <span>阅读字号</span>
        <van-button size="small" plain @click="changeReadingSize(-1)">A−</van-button>
        <strong>{{ readingSize }}px</strong>
        <van-button size="small" plain @click="changeReadingSize(1)">A+</van-button>
      </div>
      <CourseStepGuide v-if="tutorial" :tutorial="tutorial" :style="{ fontSize: readingSize + 'px' }" />
      <div v-else class="article" :style="{ fontSize: readingSize + 'px' }" v-html="safeContent"></div>
      <CourseQuiz v-if="course.id" :course-id="Number(course.id)" />
      <div class="content-end">— 已到底部，点击下方按钮标记完成 —</div>
    </div>

    <div class="page-bottom-space"></div>
    <div class="fixed-bottom">
      <van-button type="primary" size="large" block :disabled="finished" @click="markDone">
        {{ finished ? '✅ 已完成学习' : '标记完成' }}
      </van-button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import { getCourseDetail } from '../api/course'
import { saveStudyRecord } from '../api/study'
import { createStudyClock } from '../utils/studyClock'
import { mediaUrl } from '../utils/api-base'
import TtsPlayer from '../components/TtsPlayer.vue'
import CourseStepGuide from '../components/CourseStepGuide.vue'
import CourseQuiz from '../components/CourseQuiz.vue'
import { courseTutorials } from '../utils/course-tutorials'
import { sanitizeHtml } from '../utils/sanitizeHtml'

const route = useRoute()
const router = useRouter()
const id = route.params.id

const course = ref({})
const progress = ref(0)
const finished = ref(false)
const videoWrapRef = ref<HTMLElement | null>(null)
const biliFrameRef = ref<HTMLIFrameElement | null>(null)
const videoFullscreen = ref(false)
const videoPlaying = ref(false)
const videoCollapsed = ref(false)
const videoSticky = computed(() => videoPlaying.value)
const videoRef = ref(null)
const contentRef = ref(null)
const readingSize = ref(18)
const tutorial = computed(() => course.value.title ? courseTutorials[Number(id)] : null)
const safeContent = computed(() => sanitizeHtml(course.value.content) || '<p>本课程暂未提供图文内容。</p>')

const savedAt = ref(0) // 已保存过的最高进度
const studyClock = createStudyClock()
let disposed = false
const onVisibilityChange = () => {
  studyClock.setVisible(document.visibilityState === 'visible')
  if (document.visibilityState !== 'visible') saveProgress(progress.value)
}
let savedMinutes = 0
let saveTimer = null
let saving = false // 保存请求在途标记，避免并发重复请求
let needResave = false // 在途期间进度又前进，完成后补存一次

// 听全文文字（去掉 HTML 标签）
const listenText = computed(() => {
  if (tutorial.value) {
    const t = tutorial.value
    return [t.goal, t.preparation, ...t.steps.map((s, i) => `第${i + 1}步，${s.title}。${s.action}。${s.check}`), t.warning, t.practice].join('。')
  }
  const c = course.value
  const text = (c.content || '')
    .replace(/<[^>]+>/g, ' ')
    .replace(/\s+/g, ' ')
    .trim()
  return text || c.intro || c.title || ''
})

// B站视频：videoUrl 存视频页链接，内嵌官方播放器播放
const isBiliUrl = (u) => /bilibili\.com\/video\/|b23\.tv\//.test(u || '')
const biliEmbedUrl = (u) => {
  const m = (u || '').match(/\/video\/(BV[\w]+)/i)
  return m ? `https://player.bilibili.com/player.html?bvid=${m[1]}&autoplay=0&danmaku=0&high_quality=1` : ''
}

/** 保存学习进度（自动去重，已完成提示积分；请求串行化防止并发重复插入） */
const saveProgress = (p) => {
  const target = Math.min(100, Math.max(p, progress.value))
  const elapsedMinutes = studyClock.minutes()
  if (savedAt.value >= target && elapsedMinutes <= savedMinutes) return
  progress.value = target
  doSave(target)
}

const doSave = async (target) => {
  if (saving) {
    needResave = true
    return
  }
  saving = true
  try {
    const elapsedMinutes = studyClock.minutes()
    const deltaMinutes = Math.max(0, elapsedMinutes - savedMinutes)
    await saveStudyRecord({
      courseId: Number(id),
      progress: Math.round(target),
      // 完成课程至少计 1 分钟，避免学习记录与周报出现 0 分钟
      studyTime: target >= 100 ? Math.max(1, deltaMinutes) : deltaMinutes
    })
    savedMinutes = elapsedMinutes
    savedAt.value = Math.max(savedAt.value, target)
    if (target >= 100 && !finished.value) {
      finished.value = true
      const points = Number(course.value.points || 0)
      showToast(`完成学习 +${points} 积分`)
    }
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving = false
    // 在途期间进度又前进了，按最新进度补存
    if (needResave) {
      needResave = false
      doSave(Math.round(progress.value))
    }
  }
}

// 视频：按播放时间 / 总时长计算进度
const onTimeUpdate = () => {
  const v = videoRef.value
  if (!v || !v.duration) return
  progress.value = Math.max(progress.value, Math.min(100, (v.currentTime / v.duration) * 100))
}

const onVideoPlaying = () => {
  videoPlaying.value = true
  studyClock.setPlaying(true)
}

const onVideoPaused = () => {
  videoPlaying.value = false
  studyClock.setPlaying(false)
}

const onVideoEnd = () => {
  videoPlaying.value = false
  studyClock.setPlaying(false)
  saveProgress(100)
}

// B站跨域 iframe 无法直接读播放状态：当焦点落入 iframe 时视为开始播放并自动吸顶
const onWindowBlur = () => {
  if (biliFrameRef.value && document.activeElement === biliFrameRef.value && !videoCollapsed.value) {
    videoPlaying.value = true
  }
}

const toggleVideoSticky = () => {
  videoPlaying.value = !videoPlaying.value
}

const collapseVideo = () => {
  if (videoRef.value && typeof (videoRef.value as HTMLVideoElement).pause === 'function') {
    ;(videoRef.value as HTMLVideoElement).pause()
  }
  videoPlaying.value = false
  videoCollapsed.value = true
}

// 图文：整页自然滚动进度
const onPageScroll = () => {
  studyClock.read()
  const doc = document.documentElement
  const scrollTop = window.scrollY || doc.scrollTop || 0
  const max = doc.scrollHeight - window.innerHeight
  if (max <= 0) return
  progress.value = Math.max(progress.value, Math.min(100, (scrollTop / max) * 100))
  if (progress.value >= 70) saveProgress(70) // 滚动到 70% 算 70
}

const markDone = () => {
  saveProgress(100)
}

const changeReadingSize = (delta) => {
  readingSize.value = Math.max(16, Math.min(26, readingSize.value + delta))
}

const syncFullscreenState = () => {
  const fsEl = document.fullscreenElement || (document as any).webkitFullscreenElement
  videoFullscreen.value = Boolean(fsEl && videoWrapRef.value && (fsEl === videoWrapRef.value || videoWrapRef.value.contains(fsEl)))
}

const toggleVideoFullscreen = async () => {
  const el = videoWrapRef.value as any
  if (!el) return
  try {
    const fsEl = document.fullscreenElement || (document as any).webkitFullscreenElement
    if (fsEl) {
      if (document.exitFullscreen) await document.exitFullscreen()
      else if ((document as any).webkitExitFullscreen) await (document as any).webkitExitFullscreen()
    } else {
      if (el.requestFullscreen) await el.requestFullscreen()
      else if (el.webkitRequestFullscreen) await el.webkitRequestFullscreen()
      else if ((videoRef.value as any)?.webkitEnterFullscreen) (videoRef.value as any).webkitEnterFullscreen()
    }
  } catch {
    showToast('当前播放器暂不支持全屏')
  }
}

onMounted(async () => {
  try {
    const res = await getCourseDetail(id)
    // 后端返回 { course: {...}, progress: 已有进度 }
    course.value = res.data.course || {}
    const prev = Number(res.data.progress) || 0
    progress.value = prev
    savedAt.value = prev
    finished.value = prev >= 100
  } catch (e) {
    // 拦截器已提示
  }
  if (disposed) return
  studyClock.setVisible(document.visibilityState === 'visible')
  if (!course.value.videoUrl) studyClock.read()
  document.addEventListener('visibilitychange', onVisibilityChange)
  document.addEventListener('fullscreenchange', syncFullscreenState)
  document.addEventListener('webkitfullscreenchange', syncFullscreenState)
  window.addEventListener('scroll', onPageScroll, { passive: true })
  window.addEventListener('blur', onWindowBlur)
  // Save only effective minutes or changed progress.
  saveTimer = setInterval(() => {
    saveProgress(progress.value)
  }, 15000)
})

onBeforeUnmount(() => {
  disposed = true
  studyClock.setVisible(false)
  document.removeEventListener('visibilitychange', onVisibilityChange)
  document.removeEventListener('fullscreenchange', syncFullscreenState)
  document.removeEventListener('webkitfullscreenchange', syncFullscreenState)
  window.removeEventListener('scroll', onPageScroll)
  window.removeEventListener('blur', onWindowBlur)
  if (saveTimer) clearInterval(saveTimer)
  // 离开页面时兜底保存
  saveProgress(progress.value)
})
</script>

<style scoped>
.video-stage {
  transition: box-shadow 0.2s ease;
}

.video-stage.is-sticky {
  position: sticky;
  top: var(--app-safe-top, 0px);
  z-index: 20;
  padding-top: 4px;
  padding-bottom: 6px;
  background: var(--app-bg, #f6f8f5);
  box-shadow: 0 6px 18px rgba(17, 24, 39, 0.08);
}

.video-toolbar {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 8px;
  padding: 6px 16px 2px;
}

.video-wrap:fullscreen,
.video-wrap.is-fullscreen {
  position: relative;
  width: 100vw;
  height: 100vh;
  margin: 0;
  padding: 0;
  border-radius: 0 !important;
  background: #000;
  display: flex;
  align-items: center;
  justify-content: center;
}

.video-wrap:fullscreen .course-video,
.video-wrap.is-fullscreen .course-video {
  width: 100% !important;
  height: 100% !important;
  max-height: 100vh;
  aspect-ratio: auto !important;
  border: none;
}

.video-fs-exit {
  position: fixed;
  top: 16px;
  right: 18px;
  z-index: 9999;
  padding: 8px 14px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-radius: 999px;
  background: rgba(0, 0, 0, 0.62);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
}
</style>
