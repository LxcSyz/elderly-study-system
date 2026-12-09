<template>
  <section v-if="questions.length" class="quiz-box" aria-label="课后互动小练">
    <div class="quiz-head">
      <div>
        <h3 class="quiz-title">📝 课后小练</h3>
        <p class="quiz-sub">点一点选答案，测测刚才学会了吗（第 {{ current + 1 }} / {{ questions.length }} 题）</p>
      </div>
      <van-tag type="success" round size="medium">已答对 {{ correctCount }} 题</van-tag>
    </div>

    <div v-if="!finished && currentItem" class="quiz-body">
      <p class="quiz-question">{{ currentItem.question }}</p>

      <div class="quiz-tts">
        <TtsPlayer :text="readQuestionText" :prefetch="false" />
      </div>

      <div class="quiz-options">
        <button
          v-for="opt in currentOptions"
          :key="opt.key"
          type="button"
          class="quiz-opt"
          :class="optionClass(opt.key)"
          :disabled="selected !== null"
          @click="choose(opt.key)"
        >
          <span class="opt-letter">{{ opt.key }}</span>
          <span class="opt-text">{{ opt.text }}</span>
          <span v-if="selected !== null && opt.key === currentItem.correctOption" class="opt-mark">✓</span>
          <span v-else-if="selected === opt.key && opt.key !== currentItem.correctOption" class="opt-mark">✕</span>
        </button>
      </div>

      <div v-if="selected !== null" class="quiz-feedback" :class="isCorrect ? 'ok' : 'wrong'">
        <div class="feedback-title">
          {{ isCorrect ? '🎉 答对啦，真棒！' : `💡 再记一下，正确答案是 ${currentItem.correctOption}` }}
        </div>
        <p v-if="currentItem.explanation" class="feedback-text">{{ currentItem.explanation }}</p>
        <div class="feedback-tts">
          <TtsPlayer :text="readExplanationText" :prefetch="false" />
        </div>
        <van-button block type="primary" size="large" class="next-btn" @click="next">
          {{ current + 1 < questions.length ? '下一题' : '查看练习成绩' }}
        </van-button>
      </div>
    </div>

    <div v-else-if="finished" class="quiz-summary">
      <div class="summary-emoji">{{ correctCount === questions.length ? '🏆' : '👏' }}</div>
      <div class="summary-title">
        {{ correctCount === questions.length ? '全部答对，已经掌握啦！' : `答对 ${correctCount} / ${questions.length} 题，继续加油！` }}
      </div>
      <p class="summary-sub">多练一遍记得更牢，点下方按钮可以再测一次。</p>
      <van-button plain type="primary" round size="large" @click="restart">再做一遍</van-button>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import TtsPlayer from './TtsPlayer.vue'
import { getCourseQuizzes, type CourseQuizItem } from '../api/quiz'

const props = defineProps({
  courseId: { type: Number, required: true }
})

const questions = ref<CourseQuizItem[]>([])
const current = ref(0)
const selected = ref<string | null>(null)
const correctCount = ref(0)
const finished = ref(false)

const currentItem = computed(() => questions.value[current.value] || null)

const currentOptions = computed(() => {
  const item = currentItem.value
  if (!item) return []
  const list: { key: 'A' | 'B' | 'C' | 'D'; text: string }[] = []
  if (item.optionA) list.push({ key: 'A', text: item.optionA })
  if (item.optionB) list.push({ key: 'B', text: item.optionB })
  if (item.optionC) list.push({ key: 'C', text: item.optionC })
  if (item.optionD) list.push({ key: 'D', text: item.optionD })
  return list
})

const isCorrect = computed(
  () => selected.value !== null && currentItem.value !== null && selected.value === currentItem.value.correctOption
)

const readQuestionText = computed(() => {
  if (!currentItem.value) return ''
  const opts = currentOptions.value.map((o) => `选项${o.key}，${o.text}`).join('。')
  return `第${current.value + 1}题：${currentItem.value.question}。${opts}`
})

const readExplanationText = computed(() => {
  if (!currentItem.value) return ''
  const prefix = isCorrect.value
    ? '恭喜您答对了！'
    : `这道题的正确答案是${currentItem.value.correctOption}。`
  return `${prefix}${currentItem.value.explanation || ''}`
})

const choose = (key: string) => {
  if (selected.value !== null || !currentItem.value) return
  selected.value = key
  if (key === currentItem.value.correctOption) {
    correctCount.value += 1
  }
}

const optionClass = (key: string) => {
  if (selected.value === null || !currentItem.value) return ''
  if (key === currentItem.value.correctOption) return 'is-correct'
  if (key === selected.value) return 'is-wrong'
  return 'is-dim'
}

const next = () => {
  if (current.value + 1 < questions.value.length) {
    current.value += 1
    selected.value = null
  } else {
    finished.value = true
  }
}

const restart = () => {
  current.value = 0
  selected.value = null
  correctCount.value = 0
  finished.value = false
}

const loadQuizzes = async () => {
  restart()
  if (!props.courseId) {
    questions.value = []
    return
  }
  try {
    const res = await getCourseQuizzes(props.courseId)
    questions.value = Array.isArray(res.data) ? res.data : []
  } catch {
    questions.value = []
  }
}

watch(() => props.courseId, loadQuizzes, { immediate: true })
</script>

<style scoped>
.quiz-box {
  margin-top: 22px;
  padding: 18px 16px;
  border-radius: 18px;
  background: var(--app-surface, #fff);
  border: 1px solid var(--app-border, #e3ece6);
}
.quiz-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}
.quiz-title {
  margin: 0;
  font-size: 20px;
  color: var(--app-ink, #203c2c);
}
.quiz-sub {
  margin: 4px 0 0;
  font-size: 14px;
  color: var(--app-muted, #5d7063);
}
.quiz-question {
  margin: 0 0 12px;
  font-size: 19px;
  font-weight: 700;
  line-height: 1.6;
  color: var(--app-ink, #203c2c);
}
.quiz-tts {
  margin-bottom: 14px;
}
.quiz-options {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.quiz-opt {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  min-height: 54px;
  padding: 12px 14px;
  border-radius: 14px;
  border: 2px solid var(--app-border, #e3ece6);
  background: var(--app-bg, #f4f8f5);
  color: var(--app-ink, #203c2c);
  text-align: left;
  font: inherit;
  font-size: 17px;
  line-height: 1.5;
  cursor: pointer;
  transition: transform 0.14s ease;
}
.quiz-opt:active:not(:disabled) {
  transform: scale(0.985);
}
.opt-letter {
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  background: #ffffff;
  border: 1px solid var(--app-border, #cbd5e1);
  display: grid;
  place-items: center;
  font-weight: 800;
  color: #16884b;
}
.opt-text {
  flex: 1;
}
.opt-mark {
  flex-shrink: 0;
  font-size: 20px;
  font-weight: 800;
}
.quiz-opt.is-correct {
  border-color: #15803d;
  background: #dcfce7;
  color: #14532d;
}
.quiz-opt.is-correct .opt-letter {
  background: #15803d;
  color: #ffffff;
  border-color: #15803d;
}
.quiz-opt.is-wrong {
  border-color: #dc2626;
  background: #fee2e2;
  color: #7f1d1d;
}
.quiz-opt.is-wrong .opt-letter {
  background: #dc2626;
  color: #ffffff;
  border-color: #dc2626;
}
.quiz-opt.is-dim {
  opacity: 0.6;
}
.quiz-feedback {
  margin-top: 16px;
  padding: 14px;
  border-radius: 14px;
}
.quiz-feedback.ok {
  background: #f0fdf4;
  border: 1px solid #86efac;
}
.quiz-feedback.wrong {
  background: #fff7ed;
  border: 1px solid #fdba74;
}
.feedback-title {
  font-size: 18px;
  font-weight: 700;
  margin-bottom: 6px;
  color: var(--app-ink, #203c2c);
}
.feedback-text {
  margin: 0 0 12px;
  font-size: 16px;
  line-height: 1.7;
  color: var(--app-ink, #203c2c);
}
.feedback-tts {
  margin-bottom: 12px;
}
.next-btn {
  margin-top: 4px;
}
.quiz-summary {
  text-align: center;
  padding: 16px 8px;
}
.summary-emoji {
  font-size: 46px;
  margin-bottom: 8px;
}
.summary-title {
  font-size: 20px;
  font-weight: 800;
  color: var(--app-ink, #203c2c);
  margin-bottom: 6px;
}
.summary-sub {
  margin: 0 0 16px;
  font-size: 15px;
  color: var(--app-muted, #5d7063);
}
</style>
