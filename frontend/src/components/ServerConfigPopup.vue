<template>
  <van-popup
    :show="show"
    position="bottom"
    round
    teleport="body"
    @update:show="emit('update:show', $event)"
  >
    <div class="server-popup">
      <h3 class="server-popup-title">🌐 服务器地址设置</h3>
      <p class="server-popup-tip">
        切换 Wi-Fi 后，如电脑局域网 IP 变化，可在此修改后端地址（无需重新安装 App）。
      </p>

      <div class="server-current">
        <div>当前生效：<span>{{ activeOrigin || '同源代理' }}</span></div>
        <div v-if="defaultOrigin" class="server-default">默认地址：{{ defaultOrigin }}</div>
      </div>

      <van-field
        v-model="inputValue"
        label="服务器地址"
        label-width="96"
        placeholder="如 http://192.168.1.10:8081"
        clearable
        autocomplete="off"
      />
      <div class="server-hint">支持直接填写 IP:端口（如 192.168.1.10:8081），不含 /api</div>

      <div class="server-actions">
        <van-button
          block
          plain
          type="primary"
          size="large"
          :loading="testing"
          @click="onTest"
        >
          测试连接
        </van-button>
        <van-button
          block
          type="primary"
          size="large"
          @click="onSave"
        >
          保存并使用
        </van-button>
        <van-button
          v-if="hasCustom"
          block
          plain
          type="warning"
          size="large"
          @click="onReset"
        >
          恢复默认地址
        </van-button>
      </div>
    </div>
  </van-popup>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import axios from 'axios'
import { showToast } from 'vant'
import {
  DEFAULT_API_ORIGIN,
  getApiOrigin,
  getCustomApiOrigin,
  setCustomApiOrigin
} from '../utils/api-base'
import { normalizeServerOriginInput } from '../utils/api-origin'

const props = defineProps<{ show: boolean }>()
const emit = defineEmits<{
  (e: 'update:show', val: boolean): void
  (e: 'updated', origin: string): void
}>()

const defaultOrigin = DEFAULT_API_ORIGIN
const activeOrigin = ref(getApiOrigin())
const hasCustom = ref(Boolean(getCustomApiOrigin()))
const inputValue = ref(getApiOrigin())
const testing = ref(false)

watch(
  () => props.show,
  (visible) => {
    if (visible) {
      activeOrigin.value = getApiOrigin()
      hasCustom.value = Boolean(getCustomApiOrigin())
      inputValue.value = activeOrigin.value
    }
  }
)

const onTest = async () => {
  if (testing.value) return
  let normalized = ''
  try {
    normalized = normalizeServerOriginInput(inputValue.value)
  } catch (err: any) {
    showToast(err?.message || '地址格式不正确')
    return
  }
  testing.value = true
  try {
    const res = await (axios as any).get(`${normalized}/api/course/list`, {
      params: { pageNum: 1, pageSize: 1 },
      timeout: 5000
    })
    if (res?.data?.code === 200) {
      inputValue.value = normalized
      showToast('连接成功，后端服务正常')
    } else {
      showToast('已连通地址，但服务返回异常')
    }
  } catch {
    showToast('连接失败，请检查 IP、端口和 Wi-Fi')
  } finally {
    testing.value = false
  }
}

const onSave = () => {
  try {
    const updated = setCustomApiOrigin(inputValue.value)
    activeOrigin.value = updated
    hasCustom.value = Boolean(getCustomApiOrigin())
    emit('updated', updated)
    emit('update:show', false)
    showToast(`已切换服务器：${updated}`)
  } catch (err: any) {
    showToast(err?.message || '服务器地址格式不正确')
  }
}

const onReset = () => {
  const updated = setCustomApiOrigin('')
  activeOrigin.value = updated
  hasCustom.value = false
  inputValue.value = updated
  emit('updated', updated)
  emit('update:show', false)
  showToast('已恢复默认服务器地址')
}
</script>

<style scoped>
.server-popup {
  padding: 20px 18px 24px;
}

.server-popup-title {
  margin: 0 0 8px;
  font-size: 20px;
  font-weight: 700;
  color: #1f2937;
}

.server-popup-tip {
  margin: 0 0 14px;
  font-size: 14px;
  line-height: 1.5;
  color: #4b5563;
}

.server-current {
  margin-bottom: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f3f4f6;
  font-size: 14px;
  line-height: 1.6;
  color: #374151;
  word-break: break-all;
}

.server-current span {
  font-weight: 600;
  color: #111827;
}

.server-default {
  font-size: 13px;
  color: #6b7280;
}

.server-hint {
  margin: 6px 4px 16px;
  font-size: 13px;
  color: #6b7280;
}

.server-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
</style>
