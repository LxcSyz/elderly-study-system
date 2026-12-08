<template>
  <section class="step-guide">
    <h2>跟着图片，一步一步学</h2>
    <p>{{ tutorial.goal }}</p>
    <p class="guide-note">准备：{{ tutorial.preparation }}</p>
    <p class="guide-note">以下为教学示意图，并非真实应用截图。菜单位置以您的手机为准。</p>
    <article v-for="(step, index) in tutorial.steps" :key="index" class="step-card">
      <h3><span>{{ index + 1 }}</span>{{ step.title }}</h3>
      <p>{{ step.action }}</p>
      <button type="button" class="diagram-button" :aria-label="`放大第${index + 1}步示意图`" @click="selected = step">
        <svg viewBox="0 0 380 330" role="img" :aria-label="`${step.screen}，重点位置：${step.rows[step.target]}`">
          <rect x="40" y="5" width="300" height="315" rx="24" fill="#f8fafc" stroke="#334155" stroke-width="3" />
          <text x="190" y="43" text-anchor="middle" fill="#0f172a" font-size="19">{{ step.screen }}</text>
          <g v-for="(row, n) in step.rows" :key="n">
            <rect x="55" :y="65 + n * 55" width="270" height="45" rx="8" :fill="n === step.target ? (step.danger ? '#fee2e2' : '#dcfce7') : '#fff'" :stroke="n === step.target ? (step.danger ? '#b91c1c' : '#15803d') : '#e2e8f0'" :stroke-width="n === step.target ? 3 : 1" />
            <text x="68" :y="94 + n * 55" fill="#0f172a" font-size="16">{{ row }}</text>
            <text v-if="n === step.target" x="305" :y="94 + n * 55" text-anchor="end" fill="#15803d" font-size="22">←</text>
          </g>
          <text x="190" y="300" text-anchor="middle" fill="#475569" font-size="14">带边框和箭头的位置是本步重点</text>
        </svg>
        <span>点图片可放大查看</span>
      </button>
      <p class="step-check"><strong>做到这一步：</strong>{{ step.check }}</p>
    </article>
    <div class="guide-warning"><strong>请记住</strong><p>{{ tutorial.warning }}</p></div>
    <div class="guide-practice"><strong>自己试一试</strong><p>{{ tutorial.practice }}</p></div>
    <van-popup :show="!!selected" round closeable teleport="body" :style="{ width: '92%', maxWidth: '640px', maxHeight: '85vh', overflowY: 'auto' }" @update:show="selected = null">
      <div v-if="selected" class="diagram-detail">
        <h3>{{ selected.title }}</h3>
        <p>{{ selected.action }}</p>
        <div class="large-screen">
          <h4>{{ selected.screen }}</h4>
          <div v-for="(row, n) in selected.rows" :key="n" :class="{ highlighted: n === selected.target }">{{ row }} <span v-if="n === selected.target">←</span></div>
        </div>
        <p>{{ selected.check }}</p>
        <van-button block type="primary" @click="selected = null">看清了，返回步骤</van-button>
      </div>
    </van-popup>
  </section>
</template>

<script setup lang="ts">
import { ref } from 'vue'
defineProps({ tutorial: { type: Object, required: true } })
const selected = ref(null)
</script>

<style scoped>
.step-guide { color: #172b20; line-height: 1.8; }
.step-guide h2 { font-size: 22px; margin: 0 0 12px; }
.guide-note { font-size: 16px; color: #475569; }
.step-card { margin: 22px 0; padding: 16px; border: 1px solid #cbd5e1; border-radius: 14px; background: #fff; }
.step-card h3 { display: flex; gap: 10px; align-items: center; font-size: 20px; margin: 0; }
.step-card h3 span { background: #15803d; color: #fff; border-radius: 50%; min-width: 32px; text-align: center; }
.diagram-button { display: block; width: 100%; padding: 8px; background: #f1f5f9; border: 0; border-radius: 12px; cursor: zoom-in; color: #475569; font: inherit; }
.diagram-button svg { display: block; width: 100%; max-width: 420px; margin: auto; }
.diagram-button span { font-size: 15px; }
.step-check { background: #f0fdf4; padding: 12px; border-left: 4px solid #15803d; }
.guide-warning, .guide-practice { padding: 16px; border-radius: 12px; background: #fff7ed; margin: 16px 0; }
.guide-practice { background: #f0fdf4; }
.diagram-detail { padding: 28px 18px 18px; line-height: 1.7; }
.large-screen { border: 3px solid #334155; border-radius: 18px; padding: 16px; background: #f8fafc; }
.large-screen h4 { margin: 0 0 14px; text-align: center; }
.large-screen div { padding: 16px 8px; margin: 8px 0; border: 1px solid #cbd5e1; border-radius: 8px; font-size: 18px; }
.large-screen .highlighted { border: 3px solid #15803d; background: #dcfce7; }
.highlighted span { float: right; }
</style>
