<template>
  <div class="admin-page">
    <div class="admin-toolbar">
      <van-search v-model="keyword" placeholder="搜索课程标题、简介或地区" clearable />
      <div class="toolbar-actions">
        <van-button
          v-for="tab in statusTabs"
          :key="tab.value"
          size="small"
          :type="statusFilter === tab.value ? 'primary' : 'default'"
          :plain="statusFilter !== tab.value"
          @click="statusFilter = tab.value"
        >
          {{ tab.label }}
        </van-button>
        <van-button type="primary" size="small" icon="plus" @click="goAdd">新增课程</van-button>
      </div>
    </div>

    <van-empty v-if="loaded && !filteredList.length" :description="keyword || statusFilter !== 'all' ? '未找到符合条件的课程' : '暂无课程'" image-size="90" />

    <!-- 课程卡片列表 -->
    <div class="admin-course-card course-admin-row" v-for="item in filteredList" :key="item.id">
      <img v-if="item.cover" :src="mediaUrl(item.cover)" :alt="item.title" class="admin-course-thumb" />
      <div v-else class="admin-course-thumb admin-course-thumb-empty">
        <van-icon name="notes-o" size="26" />
      </div>
      <div class="admin-course-main">
        <div class="course-line">
          <span class="c-title">{{ item.title }}</span>
          <van-tag :type="item.status === 1 ? 'success' : 'warning'">{{ item.status === 1 ? '已上架' : '已下架' }}</van-tag>
        </div>
        <div class="c-line">分类：{{ categoryName(item.categoryId) }} · 时长：{{ item.duration || 0 }} 分钟 · 积分：{{ item.pointsReward ?? item.points ?? 0 }} · 地区：{{ [item.province, item.city, item.district].filter(Boolean).join(' / ') || '全国通用' }}</div>
        <div class="c-line">{{ item.intro || '暂无课程简介' }}</div>
        <div class="user-actions">
          <van-button size="small" type="primary" plain icon="edit" @click="goEdit(item)">编辑与互动题</van-button>
          <van-button size="small" type="success" plain icon="records-o" @click="openLearners(item)">学习记录</van-button>
          <van-button size="small" type="warning" plain @click="toggleStatus(item)">
            {{ item.status === 1 ? '下架' : '上架' }}
          </van-button>
          <van-button size="small" type="danger" plain @click="removeCourse(item)">删除</van-button>
        </div>
      </div>
    </div>

    <!-- 学习记录弹窗：该课程被哪些用户学过 -->
    <van-popup v-model:show="showLearners" position="bottom" round :style="{ maxHeight: '70%' }">
      <div class="popup-body">
        <h3 class="page-title">📖 学习记录：{{ learnerCourse?.title }}</h3>
        <div v-if="loadingLearners" class="tab-loading"><van-loading size="24" />加载中...</div>
        <van-empty v-else-if="!learners.length" description="还没有用户学习过这门课" image-size="80" />
        <van-cell v-for="r in learners" :key="r.userId" :title="r.userName || `用户 ${r.userId}`">
          <template #label>
            累计 {{ formatMinutes(r.studyTime) }} · 进度 {{ r.progress || 0 }}% ·
            最近 {{ formatDate(r.lastStudyTime) }}
          </template>
          <template #value>
            <van-tag :type="r.isFinish === 1 ? 'success' : 'warning'">
              {{ r.isFinish === 1 ? '已完成' : '学习中' }}
            </van-tag>
          </template>
        </van-cell>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { deleteCourse, getCourseList, updateCourse } from '../../api/course'
import { getCategoryList } from '../../api/category'
import { getCourseLearners } from '../../api/study'
import { mediaUrl } from '../../utils/api-base'

const router = useRouter()

const list = ref<any[]>([])
const loaded = ref(false)
const keyword = ref('')
const statusFilter = ref<'all' | '1' | '0'>('all')
const statusTabs: { label: string; value: 'all' | '1' | '0' }[] = [
  { label: '全部', value: 'all' },
  { label: '已上架', value: '1' },
  { label: '已下架', value: '0' }
]
const filteredList = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return list.value.filter((item) => {
    if (statusFilter.value !== 'all' && String(item.status) !== statusFilter.value) return false
    if (!kw) return true
    const hay = `${item.title || ''} ${item.intro || ''} ${item.province || ''} ${item.city || ''}`.toLowerCase()
    return hay.includes(kw)
  })
})

const categories = ref<any[]>([])

// ---------- 学习记录（该课程被哪些用户学过） ----------
const showLearners = ref(false)
const loadingLearners = ref(false)
const learnerCourse = ref<any>(null)
const learners = ref<any[]>([])

const openLearners = async (item: any) => {
  learnerCourse.value = item
  learners.value = []
  showLearners.value = true
  loadingLearners.value = true
  try {
    const res = await getCourseLearners(item.id)
    learners.value = res.data || []
  } catch (e) {
    // 拦截器已提示
  } finally {
    loadingLearners.value = false
  }
}

const formatMinutes = (min: any) => {
  const m = Number(min || 0)
  if (m < 60) return `${m}分钟`
  const h = Math.floor(m / 60)
  return m % 60 ? `${h}小时${m % 60}分钟` : `${h}小时`
}

const formatDate = (t: any) => {
  if (!t) return '-'
  return String(t).replace('T', ' ').slice(0, 16)
}

const categoryName = (id: any) => {
  const c = categories.value.find((x) => x.id === id)
  return c ? c.name : '未分类'
}

const load = async () => {
  try {
    const res = await getCourseList({ page: 1, size: 100 })
    const data = res.data || {}
    list.value = data.list || data.records || (Array.isArray(data) ? data : [])
  } catch (e) {
    // 拦截器已提示
  }
  loaded.value = true
}

// ---------- 路由跳转 ----------
const goAdd = () => {
  router.push('/admin/courses/new')
}

const goEdit = (item: any) => {
  router.push(`/admin/courses/${item.id}/edit`)
}

// ---------- 上下架 ----------
const toggleStatus = async (item: any) => {
  const next = item.status === 1 ? 0 : 1
  try {
    // 连同封面、视频、地区一起回传：避免后端局部更新时把未传字段当成空值覆盖
    await updateCourse({
      id: item.id,
      status: next,
      cover: item.cover ?? null,
      videoUrl: item.videoUrl ?? null,
      province: item.province ?? null,
      city: item.city ?? null,
      district: item.district ?? null
    })
    item.status = next
    showToast(next === 1 ? '已上架' : '已下架')
  } catch (e) {
    // 拦截器已提示
  }
}

// ---------- 删除 ----------
const removeCourse = async (item: any) => {
  try {
    await showConfirmDialog({
      title: '删除课程',
      message: `确定删除课程「${item.title}」吗？将同时清除该课程的全部学习记录，删除后不可恢复！`,
      confirmButtonText: '确定删除',
      confirmButtonColor: '#ee0a24'
    })
  } catch (e) {
    return
  }
  try {
    await deleteCourse(item.id)
    showToast('删除成功')
    load()
  } catch (e) {
    // 拦截器已提示
  }
}

onMounted(async () => {
  load()
  try {
    // flat=true 取全部分类（含子类），否则课程挂的子分类无法显示名称
    const res = await getCategoryList({ flat: true })
    const data = res.data || []
    const listAll = Array.isArray(data) ? data : (data as any).list || []
    categories.value = listAll
  } catch (e) {
    // 拦截器已提示
  }
})
</script>

<style scoped>
.tab-loading {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 24px 0;
  color: #64748b;
}

.course-admin-row {
  display: flex;
  align-items: flex-start;
  gap: 16px;
}

.admin-course-thumb {
  width: 128px;
  height: 90px;
  border-radius: 12px;
  object-fit: cover;
  flex-shrink: 0;
  border: 1px solid #e2e8f0;
  background: #f8fafc;
}

.admin-course-thumb-empty {
  display: grid;
  place-items: center;
  background: #f1f5f9;
  color: #94a3b8;
}

.admin-course-main {
  flex: 1;
  min-width: 0;
}

@media (max-width: 640px) {
  .course-admin-row {
    gap: 12px;
  }

  .admin-course-thumb {
    width: 92px;
    height: 68px;
    border-radius: 10px;
  }
}
</style>
