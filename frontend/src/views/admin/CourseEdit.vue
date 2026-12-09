<template>
  <div class="course-edit-page">
    <!-- 顶部操作栏（桌面端静态 / 移动端 fixed） -->
    <div class="page-header">
      <button class="back-btn" type="button" @click="goBack">
        <van-icon name="arrow-left" />
        <span>返回课程列表</span>
      </button>
      <div class="page-title">{{ isEdit ? '编辑课程' : '新增课程' }}</div>
      <div class="header-actions">
        <van-button type="primary" size="small" :loading="saving" native-type="button" @click="saveCourse">
          {{ isEdit ? '保存修改' : '创建课程' }}
        </van-button>
      </div>
    </div>

    <div v-if="loading" class="edit-loading">
      <van-loading size="32" />
      <span>加载中...</span>
    </div>

    <van-empty v-else-if="loadError" :description="loadError" />

    <van-form v-else @submit.prevent="saveCourse" class="edit-form">
      <!-- 左列：基本信息 + 学习设置 + 适用地区 -->
      <div class="form-col">
        <div class="form-card">
          <div class="card-title">📋 基本信息</div>
          <van-field
            v-model="form.title"
            label="课程标题"
            placeholder="请输入课程标题"
            :rules="[{ required: true, message: '请输入课程标题' }]"
          />
          <van-field
            :model-value="selectedCategoryText"
            is-link
            readonly
            label="课程分类"
            placeholder="请选择分类"
            @click="showCategoryPicker = true"
          />
          <van-field
            v-model="form.intro"
            label="课程简介"
            type="textarea"
            rows="2"
            autosize
            placeholder="一句话介绍这门课，会展示在课程列表"
          />
        </div>

        <div class="form-card form-card-grid">
          <div class="card-title">⚙️ 学习设置</div>
          <van-field
            v-model="form.duration"
            label="课时长(分钟)"
            type="number"
            placeholder="例如 15"
          />
          <van-field
            v-model="form.points"
            label="完成积分"
            type="number"
            placeholder="学完可得积分"
          />
        </div>

        <div class="form-card">
          <div class="card-title">📍 适用地区</div>
          <van-field
            v-model="form.province"
            label="省份"
            placeholder="留空=全国通用"
          />
          <van-field
            v-model="form.city"
            label="城市"
            placeholder="留空=全省/全国"
          />
          <van-field
            v-model="form.district"
            label="区县"
            placeholder="可留空"
          />
        </div>
      </div>

      <!-- 右列：多媒体 + 正文 -->
      <div class="form-col">
        <div class="form-card">
          <div class="card-title">🖼 封面图片（可选）</div>
          <div class="upload-row">
            <van-uploader
              :after-read="(f: any) => onUpload(f, 'cover')"
              :max-count="1"
              accept="image/*"
              :default-image="form.cover ? mediaUrl(form.cover) : undefined"
            />
            <div class="upload-hint">
              <div>建议 16:9 横版，用于课程列表封面</div>
              <div v-if="form.cover" class="file-path">当前：{{ form.cover }}</div>
              <button v-if="form.cover" class="clear-btn" type="button" @click="form.cover = ''">
                清除封面
              </button>
            </div>
          </div>
        </div>

        <div class="form-card">
          <div class="card-title">🎬 课程视频（可选）</div>
          <div class="upload-row">
            <van-uploader
              :after-read="(f: any) => onUpload(f, 'videoUrl')"
              :max-count="1"
              accept="video/*"
            />
            <div class="upload-hint">
              <div>上传本地视频，或在下方填入 B 站视频链接</div>
              <div v-if="form.videoUrl" class="file-path">当前：{{ form.videoUrl }}</div>
              <button v-if="form.videoUrl" class="clear-btn" type="button" @click="form.videoUrl = ''">
                清除视频
              </button>
            </div>
          </div>
          <van-field
            v-model="form.videoUrl"
            label="或粘贴链接"
            placeholder="如 https://www.bilibili.com/video/BVxxxxxx"
          />
        </div>

        <div class="form-card editor-card">
          <div class="card-title">📝 课程正文</div>
          <div class="editor-wrap">
            <Toolbar :editor="editorRef" :defaultConfig="toolbarConfig" class="editor-toolbar" />
            <Editor
              v-model="form.content"
              :defaultConfig="editorConfig"
              class="editor-body"
              @onCreated="onEditorCreated"
            />
          </div>
          <div class="editor-hint">支持直接粘贴图片、拖拽上传，像写博客一样编辑课程内容</div>
        </div>

        <CourseQuizEditor :course-id="courseId" />
      </div>
    </van-form>

    <!-- 移动端底部按钮栏（桌面端隐藏） -->
    <div class="form-footer mobile-only">
      <van-button block type="primary" native-type="button" size="large" :loading="saving" @click="saveCourse">
        {{ isEdit ? '保存修改' : '创建课程' }}
      </van-button>
      <van-button block type="default" native-type="button" size="large" @click="goBack" :disabled="saving">
        取消
      </van-button>
    </div>

    <!-- 分类选择弹窗（点击触发） -->
    <van-popup v-model:show="showCategoryPicker" position="bottom" round>
      <div class="picker-popup">
        <div class="picker-header">
          <button type="button" class="picker-btn" @click="showCategoryPicker = false">取消</button>
          <span class="picker-title">选择课程分类</span>
          <button type="button" class="picker-btn picker-btn-primary" @click="confirmCategory">确认</button>
        </div>
        <van-picker
          :columns="categoryColumns"
          :model-value="[tempCategoryId]"
          @update:model-value="onTempCategoryChange"
          class="category-picker"
        />
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, shallowRef } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { showToast } from 'vant'
import '@wangeditor/editor/dist/css/style.css'
import { Editor, Toolbar } from '@wangeditor/editor-for-vue'
import { addCourse, getCourseDetail, updateCourse } from '../../api/course'
import { getCategoryList } from '../../api/category'
import { uploadFile } from '../../api/upload'
import { mediaUrl } from '../../utils/api-base'
import CourseQuizEditor from '../../components/admin/CourseQuizEditor.vue'

const route = useRoute()
const router = useRouter()

const courseId = computed(() => route.params.id ? Number(route.params.id) : null)
const isEdit = computed(() => !!courseId.value)

// ---------- 表单状态 ----------
const loading = ref(false)
const loadError = ref('')
const saving = ref(false)

const form = reactive({
  id: null as number | null,
  title: '',
  categoryId: null as number | null,
  intro: '',
  duration: '' as number | string,
  points: '' as number | string,
  content: '',
  cover: '',
  videoUrl: '',
  province: '',
  city: '',
  district: ''
})

// ---------- 分类 ----------
interface CatColumn { text: string; value: number }
const categoryColumns = ref<CatColumn[]>([])
const showCategoryPicker = ref(false)
const tempCategoryId = ref<number | null>(null)

const selectedCategoryText = computed(() => {
  const c = categoryColumns.value.find((x) => x.value === form.categoryId)
  return c ? c.text : ''
})

const onTempCategoryChange = (v: any) => {
  tempCategoryId.value = Array.isArray(v) ? v[0] : v
}

const confirmCategory = () => {
  if (tempCategoryId.value != null) {
    form.categoryId = tempCategoryId.value
  }
  showCategoryPicker.value = false
}

// ---------- 富文本正文 ----------
const editorRef = shallowRef()
const toolbarConfig = { excludeKeys: ['fullScreen', 'group-video', 'insertVideo', 'uploadVideo', 'codeBlock'] }
const editorConfig = {
  placeholder: '像写博客一样编辑课程正文，可直接从剪贴板粘贴图片',
  MENU_CONF: {
    uploadImage: {
      async customUpload(file: any, insertFn: (url: string, alt: string, href: string) => void) {
        try {
          const res = await uploadFile(file)
          const url = res.data?.url || (typeof res.data === 'string' ? res.data : '')
          if (url) {
            insertFn(mediaUrl(url), '', '')
          } else {
            showToast('图片上传失败')
          }
        } catch (e) {
          showToast('图片上传失败')
        }
      }
    }
  }
}
const onEditorCreated = (editor: any) => {
  editorRef.value = editor
}
onBeforeUnmount(() => {
  editorRef.value?.destroy()
})

// ---------- 上传（封面/视频） ----------
const onUpload = async (file: any, field: string) => {
  try {
    const res = await uploadFile(file.file)
    const url = res.data?.url || (typeof res.data === 'string' ? res.data : '')
    if (url) {
      ;(form as any)[field] = url
      file.status = 'done'
      file.message = ''
      showToast('上传成功')
    } else {
      file.status = 'failed'
      file.message = '上传失败'
    }
  } catch (e) {
    file.status = 'failed'
    file.message = '上传失败'
  }
}

// ---------- 加载分类 + 编辑时加载课程详情 ----------
const loadInitialData = async () => {
  loading.value = true
  loadError.value = ''
  try {
    const catRes = await getCategoryList({ flat: true })
    const catData = catRes.data || []
    const listAll = Array.isArray(catData) ? catData : (catData as any).list || []
    const nameById = new Map(listAll.map((c: any) => [c.id, c.name]))
    categoryColumns.value = listAll.map((c: any) => {
      const parentName = c.parentId ? nameById.get(c.parentId) : ''
      return { text: parentName ? `${parentName} / ${c.name}` : c.name, value: c.id }
    })
    if (!form.categoryId && categoryColumns.value.length) {
      form.categoryId = categoryColumns.value[0].value
    }

    if (isEdit.value && courseId.value) {
      const res = await getCourseDetail(courseId.value)
      const wrapper = (res.data as any) || {}
      const d = wrapper.course || wrapper
      if (d && d.id) {
        Object.assign(form, {
          id: d.id,
          title: d.title || '',
          categoryId: d.categoryId ?? (categoryColumns.value[0]?.value ?? null),
          intro: d.intro || '',
          duration: d.duration ?? '',
          points: d.points ?? '',
          content: d.content || '',
          cover: d.cover || '',
          videoUrl: d.videoUrl || '',
          // 保留 null 让后端地区过滤正常工作（空字符串 ≠ null）
          province: d.province ?? null,
          city: d.city ?? null,
          district: d.district ?? null
        })
      }
    }
    // 同步临时值（弹窗里初始高亮）
    tempCategoryId.value = form.categoryId
  } catch (e: any) {
    loadError.value = isEdit.value ? '课程加载失败，可能已被删除' : '初始化失败'
  } finally {
    loading.value = false
  }
}

// ---------- 保存 ----------
const saveCourse = async () => {
  if (!form.title?.trim()) {
    showToast('请输入课程标题')
    return
  }
  saving.value = true
  try {
    const payload: any = { ...form }
    payload.duration = Number(payload.duration) || 0
    payload.points = Number(payload.points) || 0
    // 空字符串 → null，避免写入数据库破坏地区过滤条件
    // （后端 pageCourses 用 isNull("province") 匹配全国通用课程）
    if (!payload.province) payload.province = null
    if (!payload.city) payload.city = null
    if (!payload.district) payload.district = null
    if (!payload.cover) payload.cover = null
    if (!payload.videoUrl) payload.videoUrl = null
    if (isEdit.value) {
      await updateCourse(payload)
      showToast('保存成功')
    } else {
      await addCourse(payload)
      showToast('创建成功')
    }
    setTimeout(() => router.replace('/admin/courses'), 600)
  } catch (e) {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

const goBack = () => {
  router.replace('/admin/courses')
}

// 每次打开分类弹窗时，把当前值同步到 temp
import { watch } from 'vue'
watch(showCategoryPicker, (v) => {
  if (v) tempCategoryId.value = form.categoryId
})

onMounted(() => {
  loadInitialData()
})
</script>

<style scoped>
.course-edit-page {
  background: #f7f8fa;
  min-height: 100vh;
}

/* ---------- 顶部操作栏 ---------- */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 24px;
  background: #fff;
  border-bottom: 1px solid #ebedf0;
  position: sticky;
  top: 0;
  z-index: 10;
}

.back-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border: 1px solid #ebedf0;
  border-radius: 6px;
  background: #fff;
  color: #646566;
  cursor: pointer;
  font-size: 13px;
  transition: all 0.2s;
}

.back-btn:hover {
  color: #1989fa;
  border-color: #1989fa;
  background: #e8f3ff;
}

.page-title {
  font-size: 16px;
  font-weight: 600;
  color: #323233;
}

/* ---------- 加载 ---------- */
.edit-loading {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  padding: 80px 0;
  color: #646566;
}

/* ---------- 表单主体（桌面端双列） ---------- */
.edit-form {
  display: flex;
  gap: 18px;
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px 24px 100px;
  align-items: flex-start;
}

.form-col {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* ---------- 卡片 ---------- */
.form-card {
  background: #fff;
  border-radius: 10px;
  padding: 4px 0;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
  overflow: hidden;
}

.card-title {
  padding: 14px 16px 4px;
  font-size: 14px;
  font-weight: 600;
  color: #323233;
}

.form-card :deep(.van-cell:last-child) {
  border-bottom: none;
}

/* 学习设置：桌面端两字段并排更紧凑 */
.form-card-grid :deep(.van-cell) {
  width: 50%;
  display: inline-flex;
  vertical-align: top;
  box-sizing: border-box;
}

/* ---------- 上传区域 ---------- */
.upload-row {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  padding: 8px 16px 16px;
}

.upload-hint {
  flex: 1;
  font-size: 13px;
  color: #969799;
  line-height: 1.6;
  padding-top: 4px;
}

.file-path {
  margin-top: 4px;
  color: #07c160;
  word-break: break-all;
  font-size: 12px;
}

.clear-btn {
  margin-top: 6px;
  padding: 2px 10px;
  border: 1px solid #f08080;
  border-radius: 4px;
  background: #fff;
  color: #ee0a24;
  font-size: 12px;
  cursor: pointer;
  transition: all 0.2s;
}

.clear-btn:hover {
  background: #fef0f0;
  border-color: #ee0a24;
}

/* ---------- 富文本 ---------- */
.editor-card {
  padding-bottom: 0;
}

.editor-wrap {
  border: 1px solid #ebedf0;
  border-radius: 6px;
  overflow: hidden;
  background: #fff;
  margin: 8px 16px;
}

.editor-toolbar {
  border-bottom: 1px solid #ebedf0;
}

.editor-body {
  min-height: 360px;
  max-height: 640px;
  overflow-y: auto;
}

.editor-hint {
  padding: 4px 16px 14px;
  font-size: 12px;
  color: #969799;
}

/* ---------- 底部按钮（移动端显示） ---------- */
.form-footer {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  padding: 12px 16px calc(12px + env(safe-area-inset-bottom));
  background: #fff;
  display: flex;
  flex-direction: column;
  gap: 10px;
  border-top: 1px solid #ebedf0;
  z-index: 10;
}

.mobile-only {
  display: none;
}

/* ---------- 分类选择弹窗 ---------- */
.picker-popup {
  padding-bottom: env(safe-area-inset-bottom);
}

.picker-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid #ebedf0;
}

.picker-title {
  font-size: 15px;
  font-weight: 600;
  color: #323233;
}

.picker-btn {
  background: none;
  border: none;
  padding: 4px 10px;
  font-size: 14px;
  color: #646566;
  cursor: pointer;
}

.picker-btn-primary {
  color: #1989fa;
  font-weight: 500;
}

.category-picker {
  padding-bottom: 20px;
}

/* ---------- 移动端适配 ---------- */
@media (max-width: 768px) {
  .page-header {
    padding: 10px 12px;
  }
  .header-actions {
    display: none;
  }
  .edit-form {
    flex-direction: column;
    padding: 12px 10px 80px;
    gap: 12px;
  }
  .form-col {
    gap: 12px;
  }
  .form-card-grid :deep(.van-cell) {
    width: 100%;
    display: flex;
  }
  .mobile-only {
    display: flex;
  }
  .form-footer {
    display: flex;
  }
}
</style>
