<template>
  <div class="form-card quiz-editor-card">
    <div class="quiz-editor-head">
      <div class="card-title">📝 课后互动选择题（{{ list.length }} 题）</div>
      <van-button v-if="courseId" type="primary" size="small" native-type="button" @click="openAdd">
        ＋ 添加选择题
      </van-button>
    </div>

    <p v-if="!courseId" class="quiz-hint">请先点击「创建课程」保存后，再进入编辑页添加课后互动选择题。</p>

    <template v-else>
      <div v-if="loading" class="quiz-loading">
        <van-loading size="22">加载题目中…</van-loading>
      </div>
      <div v-else-if="!list.length" class="quiz-empty">
        暂无互动选择题，点击右上角「添加选择题」为本课程配置随堂测验。
      </div>
      <div v-else class="quiz-list">
        <div v-for="(item, index) in list" :key="item.id" class="quiz-item">
          <div class="quiz-item-top">
            <div class="quiz-item-title">
              <span class="quiz-no">第 {{ index + 1 }} 题</span>
              <span class="quiz-q">{{ item.question }}</span>
            </div>
            <div class="quiz-item-actions">
              <van-button size="mini" plain type="primary" native-type="button" @click="openEdit(item)">编辑</van-button>
              <van-button size="mini" plain type="danger" native-type="button" @click="onDelete(item)">删除</van-button>
            </div>
          </div>
          <div class="quiz-item-opts">
            <div :class="{ 'is-ans': item.correctOption === 'A' }">A. {{ item.optionA }}</div>
            <div :class="{ 'is-ans': item.correctOption === 'B' }">B. {{ item.optionB }}</div>
            <div v-if="item.optionC" :class="{ 'is-ans': item.correctOption === 'C' }">C. {{ item.optionC }}</div>
            <div v-if="item.optionD" :class="{ 'is-ans': item.correctOption === 'D' }">D. {{ item.optionD }}</div>
          </div>
          <div class="quiz-item-meta">
            <van-tag type="success" plain>正确答案：{{ item.correctOption }}</van-tag>
            <span v-if="item.explanation" class="quiz-exp">解析：{{ item.explanation }}</span>
          </div>
        </div>
      </div>
    </template>

    <!-- 添加 / 编辑弹窗 -->
    <van-popup
      v-model:show="showDialog"
      round
      closeable
      teleport="body"
      :style="{ width: '92%', maxWidth: '580px', maxHeight: '88vh', overflowY: 'auto' }"
    >
      <div class="quiz-modal">
        <h3 class="quiz-modal-title">{{ editingId ? '编辑互动选择题' : '添加互动选择题' }}</h3>
        <van-field
          v-model="draft.question"
          label="题目题干"
          type="textarea"
          rows="2"
          autosize
          required
          placeholder="请输入通俗易懂的题目，如：接到陌生电话要求转账该怎么办？"
        />
        <van-field v-model="draft.optionA" label="选项 A" required placeholder="必填" />
        <van-field v-model="draft.optionB" label="选项 B" required placeholder="必填" />
        <van-field v-model="draft.optionC" label="选项 C" placeholder="选填" />
        <van-field v-model="draft.optionD" label="选项 D" placeholder="选填" />
        <div class="correct-row">
          <span class="correct-label">正确答案</span>
          <van-radio-group v-model="draft.correctOption" direction="horizontal" class="correct-group">
            <van-radio name="A">A</van-radio>
            <van-radio name="B">B</van-radio>
            <van-radio name="C" :disabled="!draft.optionC.trim()">C</van-radio>
            <van-radio name="D" :disabled="!draft.optionD.trim()">D</van-radio>
          </van-radio-group>
        </div>
        <van-field
          v-model="draft.explanation"
          label="答案解析"
          type="textarea"
          rows="3"
          autosize
          placeholder="老人作答后会展示并支持语音朗读这段解析"
        />
        <van-field v-model="draft.sortOrder" label="排序号" type="number" placeholder="数字越小越靠前，默认 1" />
        <div class="modal-actions">
          <van-button plain native-type="button" @click="showDialog = false">取消</van-button>
          <van-button type="primary" native-type="button" :loading="submitting" @click="onSubmit">
            {{ editingId ? '保存修改' : '确认添加' }}
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import { showConfirmDialog, showToast } from 'vant'
import {
  createCourseQuiz,
  deleteCourseQuiz,
  getCourseQuizzes,
  updateCourseQuiz,
  type CourseQuizItem
} from '../../api/quiz'

const props = defineProps({
  courseId: { type: Number, default: null }
})

const list = ref<CourseQuizItem[]>([])
const loading = ref(false)
const showDialog = ref(false)
const submitting = ref(false)
const editingId = ref<number | null>(null)

const draft = reactive({
  question: '',
  optionA: '',
  optionB: '',
  optionC: '',
  optionD: '',
  correctOption: 'A' as 'A' | 'B' | 'C' | 'D',
  explanation: '',
  sortOrder: 1 as number | string
})

const loadList = async () => {
  if (!props.courseId) {
    list.value = []
    return
  }
  loading.value = true
  try {
    const res = await getCourseQuizzes(props.courseId)
    list.value = Array.isArray(res.data) ? res.data : []
  } catch {
    list.value = []
    showToast('互动选择题加载失败，请确认后端已启动并刷新重试')
  } finally {
    loading.value = false
  }
}

const openAdd = () => {
  editingId.value = null
  draft.question = ''
  draft.optionA = ''
  draft.optionB = ''
  draft.optionC = ''
  draft.optionD = ''
  draft.correctOption = 'A'
  draft.explanation = ''
  draft.sortOrder = list.value.length + 1
  showDialog.value = true
}

const openEdit = (item: CourseQuizItem) => {
  editingId.value = item.id ?? null
  draft.question = item.question || ''
  draft.optionA = item.optionA || ''
  draft.optionB = item.optionB || ''
  draft.optionC = item.optionC || ''
  draft.optionD = item.optionD || ''
  draft.correctOption = (item.correctOption || 'A') as 'A' | 'B' | 'C' | 'D'
  draft.explanation = item.explanation || ''
  draft.sortOrder = item.sortOrder ?? 1
  showDialog.value = true
}

const onSubmit = async () => {
  if (!props.courseId) return
  if (!draft.question.trim()) {
    showToast('请填写题目题干')
    return
  }
  if (!draft.optionA.trim() || !draft.optionB.trim()) {
    showToast('选项 A 和选项 B 不能为空')
    return
  }
  if (draft.correctOption === 'C' && !draft.optionC.trim()) {
    showToast('请填写选项 C 或更改正确答案')
    return
  }
  if (draft.correctOption === 'D' && !draft.optionD.trim()) {
    showToast('请填写选项 D 或更改正确答案')
    return
  }
  submitting.value = true
  try {
    const payload: CourseQuizItem = {
      courseId: props.courseId,
      question: draft.question.trim(),
      optionA: draft.optionA.trim(),
      optionB: draft.optionB.trim(),
      optionC: draft.optionC.trim() || null,
      optionD: draft.optionD.trim() || null,
      correctOption: draft.correctOption,
      explanation: draft.explanation.trim() || null,
      sortOrder: Math.max(1, Number(draft.sortOrder) || 1)
    }
    if (editingId.value) {
      await updateCourseQuiz(editingId.value, payload)
      showToast('选择题已更新')
    } else {
      await createCourseQuiz(payload)
      showToast('选择题已添加')
    }
    showDialog.value = false
    await loadList()
  } catch {
    // 拦截器已提示
  } finally {
    submitting.value = false
  }
}

const onDelete = async (item: CourseQuizItem) => {
  if (!item.id) return
  try {
    await showConfirmDialog({
      title: '删除选择题',
      message: `确定删除题目“${item.question}”吗？`
    })
  } catch {
    return
  }
  try {
    await deleteCourseQuiz(item.id)
    showToast('已删除')
    await loadList()
  } catch {
    // 拦截器已提示
  }
}

watch(() => props.courseId, loadList, { immediate: true })
</script>

<style scoped>
.quiz-editor-card {
  margin-top: 16px;
}
.quiz-editor-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}
.quiz-editor-head .card-title {
  margin-bottom: 0;
}
.quiz-hint,
.quiz-empty {
  color: #64748b;
  font-size: 14px;
  padding: 12px 0;
  margin: 0;
}
.quiz-loading {
  padding: 16px 0;
}
.quiz-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.quiz-item {
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 12px 14px;
  background: #f8fafc;
}
.quiz-item-top {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 10px;
}
.quiz-item-title {
  font-size: 15px;
  font-weight: 600;
  color: #1e293b;
  line-height: 1.5;
}
.quiz-no {
  display: inline-block;
  margin-right: 8px;
  padding: 1px 8px;
  border-radius: 999px;
  background: #dcfce7;
  color: #15803d;
  font-size: 12px;
  font-weight: 700;
}
.quiz-item-actions {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}
.quiz-item-opts {
  margin: 8px 0;
  display: grid;
  gap: 4px;
  font-size: 14px;
  color: #475569;
}
.quiz-item-opts .is-ans {
  color: #15803d;
  font-weight: 700;
}
.quiz-item-meta {
  display: flex;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 8px;
  font-size: 13px;
  color: #64748b;
}
.quiz-exp {
  flex: 1;
  min-width: 180px;
  line-height: 1.5;
}
.quiz-modal {
  padding: 20px 18px 18px;
}
.quiz-modal-title {
  margin: 0 0 12px;
  font-size: 18px;
  color: #1e293b;
}
.correct-row {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px 16px;
  border-bottom: 1px solid #f1f5f9;
}
.correct-label {
  font-size: 14px;
  color: #323233;
  width: 80px;
  flex-shrink: 0;
}
.correct-group {
  gap: 16px;
}
.modal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 16px;
}
</style>
