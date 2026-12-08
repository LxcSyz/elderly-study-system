<template>
  <div class="admin-page">
    <h3 class="page-title">📚 课程管理</h3>

    <van-button type="primary" block size="large" icon="plus" @click="goAdd">新增课程</van-button>

    <van-empty v-if="loaded && !list.length" description="暂无课程" image-size="90" />

    <!-- 课程卡片列表 -->
    <div class="admin-course-card" v-for="item in list" :key="item.id">
      <div class="course-line">
        <span class="c-title">{{ item.title }}</span>
        <van-tag :type="item.status === 1 ? 'success' : 'warning'">{{ item.status === 1 ? '上架' : '下架' }}</van-tag>
      </div>
      <div class="c-line">分类：{{ categoryName(item.categoryId) }}　时长：{{ item.duration || 0 }} 分钟　积分：{{ item.points || 0 }}</div>
      <div class="c-line">适用地区：{{ [item.province, item.city, item.district].filter(Boolean).join(' / ') || '全国通用' }}</div>
      <div class="c-line">{{ item.intro }}</div>
      <div class="user-actions">
        <van-button size="small" type="primary" plain @click="goEdit(item)">编辑</van-button>
        <van-button size="small" type="success" plain icon="records" @click="openLearners(item)">学习记录</van-button>
        <van-button size="small" type="warning" plain @click="toggleStatus(item)">
          {{ item.status === 1 ? '下架' : '上架' }}
        </van-button>
        <van-button size="small" type="danger" plain @click="removeCourse(item)">删除</van-button>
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
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showConfirmDialog, showToast } from 'vant'
import { deleteCourse, getCourseList, updateCourse } from '../../api/course'
import { getCategoryList } from '../../api/category'
import { getCourseLearners } from '../../api/study'

const router = useRouter()

const list = ref<any[]>([])
const loaded = ref(false)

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
  color: #999;
}
</style>
