<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()
const flower = ref(null)
const loading = ref(false)
const errorMessage = ref('')
const retryable = ref(false)
const bookingAvailable = computed(() => Boolean(flower.value?.bookable && router.hasRoute('place-order')))
let pending

async function load() {
  pending?.abort()
  flower.value = null
  loading.value = false
  errorMessage.value = ''
  retryable.value = false
  const id = String(route.params.id)
  if (!/^[1-9][0-9]*$/.test(id) || Number(id) > 2147483647) {
    errorMessage.value = '花束编号无效。'
    return
  }

  const controller = new AbortController()
  pending = controller
  loading.value = true
  try {
    const result = await request.get('/flower/detail/' + id, { signal: controller.signal })
    if (controller.signal.aborted) return
    if (result.code !== '200') throw new Error(result.msg || '详情暂时无法读取。')
    flower.value = result.data
  } catch (error) {
    if (controller.signal.aborted) return
    const status = error.response?.status
    if (status === 404) {
      errorMessage.value = '花束不存在，可能已被删除。'
    } else if (status === 400) {
      errorMessage.value = '花束编号无效。'
    } else {
      errorMessage.value = '详情暂时无法读取，请重试。'
      retryable.value = true
    }
  } finally {
    if (!controller.signal.aborted) loading.value = false
  }
}

function book() {
  if (!bookingAvailable.value) return
  router.push({ name: 'place-order', query: { flowerId: flower.value.id } })
}

watch(() => route.params.id, () => {
  if (route.name === 'flower-detail') load()
}, { immediate: true })
onBeforeUnmount(() => pending?.abort())
</script>

<template>
  <main class="detail">
    <router-link :to="{ name: 'flower-search', query: route.query }">返回检索结果</router-link>
    <p v-if="loading" role="status">正在读取详情…</p>
    <div v-else-if="errorMessage" role="alert">
      <p>{{ errorMessage }}</p>
      <el-button v-if="retryable" @click="load">重试</el-button>
    </div>
    <p v-else-if="flower?.status === 'OFF_SHELF'" role="status">该花束已下架，暂不可预订。</p>
    <article v-else-if="flower">
      <img v-if="flower.image" :src="flower.image" :alt="flower.name">
      <div v-else class="no-image">暂无图片</div>
      <div>
        <h1>{{ flower.name }}</h1>
        <dl>
          <dt>花语</dt><dd>{{ flower.meaning || '未填写' }}</dd>
          <dt>适用场景</dt><dd>{{ flower.occasion || '未填写' }}</dd>
          <dt>单价</dt><dd>¥{{ Number(flower.price).toFixed(2) }} / 束</dd>
          <dt>剩余量</dt><dd>{{ flower.stock }} 束</dd>
          <dt>商家</dt><dd>{{ flower.merchantName || '暂未提供' }}</dd>
          <dt>最早可送达日期</dt><dd>{{ flower.earliestDeliveryDate || '待确认' }}</dd>
        </dl>
        <el-button type="primary" :disabled="!bookingAvailable" @click="book">立即预订</el-button>
        <p v-if="flower.status === 'SOLD_OUT'" role="status">该花束已售罄。</p>
        <p v-else-if="!bookingAvailable" role="status">预订入口暂未开放。</p>
      </div>
    </article>
  </main>
</template>

<style scoped>
.detail { max-width: 920px; margin: 0 auto; padding: 28px 20px; color: #24352d; }
.detail > a { color: #336149; text-decoration: underline; }
article { display: grid; grid-template-columns: 1fr 1fr; gap: 24px; margin-top: 20px; }
article img, .no-image { width: 100%; min-height: 220px; max-height: 360px; aspect-ratio: 4 / 3; object-fit: cover; border-radius: 8px; background: #edf3ed; }
.no-image { display: grid; place-items: center; color: #52665a; }
h1 { margin: 0 0 16px; font-size: 28px; }
dl { display: grid; grid-template-columns: auto 1fr; gap: 10px 14px; margin: 0 0 20px; }
dt { color: #52665a; }
dd { margin: 0; }
@media (max-width: 600px) { article { grid-template-columns: 1fr; } }
</style>
