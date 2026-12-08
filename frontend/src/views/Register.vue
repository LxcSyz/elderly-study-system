<template>
  <div class="login-page">
    <div class="login-banner">
      <div class="login-logo"><van-icon name="friends-o" /></div>
      <h1>注册新账号</h1>
      <p>加入学习，和伙伴们一起进步</p>
    </div>

    <van-form class="login-form-wrap" @submit="onSubmit">
      <div class="login-welcome">
        <h2>创建您的学习账号</h2>
        <p>带 <b>*</b> 的内容需要填写，地区将用于推荐本地课程与服务。</p>
      </div>
      <van-cell-group inset>
        <van-field
          v-model="form.username"
          label="账号"
          placeholder="请设置登录账号"
          :rules="[{ required: true, message: '请输入账号' }]"
        />
        <van-field
          v-model="form.password"
          :type="showPassword ? 'text' : 'password'"
          label="密码"
          placeholder="请设置密码（不少于 6 位）"
          :rules="[
            { required: true, message: '请输入密码' },
            { pattern: /^.{6,}$/, message: '密码至少 6 位' }
          ]"
        >
          <template #right-icon>
            <button type="button" class="password-toggle" :aria-label="showPassword ? '隐藏密码' : '显示密码'" :aria-pressed="showPassword" @click="showPassword = !showPassword">
              <van-icon :name="showPassword ? 'eye-o' : 'closed-eye'" size="23" />
            </button>
          </template>
        </van-field>
        <van-field
          v-model="form.confirm"
          :type="showPassword ? 'text' : 'password'"
          label="确认密码"
          placeholder="请再次输入密码"
          :rules="[{ required: true, message: '请再次输入密码' }]"
        />
        <van-field v-model="form.nickname" label="昵称" placeholder="您的称呼，如：王大爷" />
        <van-field v-model="form.phone" label="手机号" type="tel" placeholder="请输入手机号" />
        <van-field
          v-model="regionText"
          is-link
          readonly
          label="常住地区"
          placeholder="请选择省/市/区（用于本地政务与课程）"
          :rules="[{ required: true, message: '请选择常住地区' }]"
          @click="showArea = true"
        />
      </van-cell-group>

      <div class="login-actions">
        <van-button round block type="primary" size="large" native-type="submit" :loading="submitting">
          注册
        </van-button>
        <van-button round block plain type="primary" size="large" native-type="button" @click="router.push('/login')">
          返回登录
        </van-button>
      </div>
    </van-form>

    <!-- 省市区选择 -->
    <van-popup v-model:show="showArea" position="bottom" round teleport="body">
      <van-area
        :area-list="areaList"
        title="选择常住地区"
        @confirm="onAreaConfirm"
        @cancel="showArea = false"
      />
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { showToast } from 'vant'
import { areaList } from '@vant/area-data'
import { registerApi } from '../api/auth'

const router = useRouter()
const form = reactive({
  username: '',
  password: '',
  confirm: '',
  nickname: '',
  phone: '',
  province: '',
  city: '',
  district: ''
})
const showArea = ref(false)
const showPassword = ref(false)
const submitting = ref(false)

const regionText = computed(
  () => [form.province, form.city, form.district].filter(Boolean).join(' / ')
)

// 保存省市区"名称"（后端按名称匹配本地政策与课程）
const onAreaConfirm = ({ selectedOptions }) => {
  const names = (selectedOptions || []).map((o) => o?.text).filter(Boolean)
  form.province = names[0] || ''
  form.city = names[1] || ''
  form.district = names[2] || ''
  showArea.value = false
}

const onSubmit = async () => {
  // 前端校验两次密码一致
  if (form.password !== form.confirm) {
    showToast('两次输入的密码不一致')
    return
  }
  if (!form.province) {
    showToast('请选择常住地区')
    return
  }
  if (submitting.value) return
  submitting.value = true
  try {
    await registerApi({
      username: form.username,
      password: form.password,
      nickname: form.nickname || form.username,
      phone: form.phone,
      province: form.province,
      city: form.city,
      district: form.district
    })
    showToast('注册成功，请登录')
    router.replace('/login')
  } catch (err) {
    showToast(err.msg || '注册失败')
  } finally {
    submitting.value = false
  }
}
</script>
