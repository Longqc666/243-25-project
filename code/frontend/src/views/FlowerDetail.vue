<script setup>
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import request from '@/utils/request'
import PlaceOrder from '@/views/PlaceOrder.vue'

const route = useRoute()
const router = useRouter()
const flower = ref(null)
const loading = ref(false)
const errorMessage = ref('')
const retryable = ref(false)
const orderOpen = ref(false)
const bookingAvailable = computed(() => Boolean(flower.value?.bookable && router.hasRoute('place-order')))
const statusTag = computed(() => {
  const map = {
    ON_SHELF: { type: 'success', text: '可预订' },
    SOLD_OUT: { type: 'warning', text: '已售罄' },
    OFF_SHELF: { type: 'info', text: '已下架' },
  }
  return map[flower.value?.status] || { type: 'info', text: flower.value?.status || '未知' }
})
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
  orderOpen.value = true
}

function onOrdered() {
  orderOpen.value = false
  router.push({ name: 'my-orders' })
}

function backToSearch() {
  router.push({ name: 'flower-search', query: route.query })
}

watch(() => route.params.id, () => {
  if (route.name === 'flower-detail') load()
}, { immediate: true })
onBeforeUnmount(() => pending?.abort())
</script>

<template>
  <div class="page">
    <section v-loading="loading" class="card detail-card">
      <div class="panel-head">
        <div>
          <h2>花束详情</h2>
          <p class="sub">确认花语、价格与库存后即可预订</p>
        </div>
        <el-button plain @click="backToSearch">返回检索</el-button>
      </div>

      <el-alert v-if="errorMessage" type="error" :closable="false" show-icon>
        <span>{{ errorMessage }}　<el-button v-if="retryable" size="small" @click="load">重试</el-button></span>
      </el-alert>

      <div v-else-if="flower" class="detail-body">
        <div class="cover">
          <img v-if="flower.image" :src="flower.image" :alt="flower.name">
          <span v-else class="no-image">暂无图片</span>
        </div>

        <div class="info">
          <div class="title-row">
            <h3>{{ flower.name }}</h3>
            <el-tag :type="statusTag.type" effect="light" round>{{ statusTag.text }}</el-tag>
          </div>

          <div class="price-row">
            <span class="price">¥{{ Number(flower.price).toFixed(2) }}<em>/束</em></span>
            <span class="stock">剩余 {{ flower.stock }} 束</span>
          </div>

          <el-descriptions :column="2" border>
            <el-descriptions-item label="花语">{{ flower.meaning || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="适用场景">{{ flower.occasion || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="商家">{{ flower.merchantName || '暂未提供' }}</el-descriptions-item>
            <el-descriptions-item label="最早可送达">{{ flower.earliestDeliveryDate || '待确认' }}</el-descriptions-item>
          </el-descriptions>

          <el-alert v-if="flower.status === 'SOLD_OUT'" title="该花束已售罄" type="warning" :closable="false" show-icon />
          <el-alert v-else-if="flower.status === 'OFF_SHELF'" title="该花束已下架，暂不可预订。" type="info"
            :closable="false" show-icon />
          <el-alert v-else-if="!bookingAvailable" title="预订入口暂未开放。" type="info" :closable="false" show-icon />

          <div class="action-row">
            <span class="hint">下单后可在「我的订单」查看状态</span>
            <el-button type="primary" size="large" class="book-btn" :disabled="!bookingAvailable" @click="book">立即预订</el-button>
          </div>
        </div>
      </div>
    </section>

    <el-dialog v-model="orderOpen" title="预订下单" width="min(620px, 92vw)" :close-on-click-modal="false" destroy-on-close>
      <PlaceOrder v-if="orderOpen && flower" :flower-id="flower.id" embedded @ordered="onOrdered" />
    </el-dialog>

    <section v-if="flower && !errorMessage" class="card notice-card">
      <h4>预订说明</h4>
      <ul>
        <li>单笔订单可订 1—99 束，下单后库存按所选数量扣减。</li>
        <li>送达日期需晚于今天，具体可选范围以日期选择器为准。</li>
        <li>售罄或下架的花束不会出现在检索结果中。</li>
        <li>同一请求重复提交只会生成一笔订单；取消后库存会在该笔订单内回补一次。</li>
      </ul>
    </section>
  </div>
</template>

<style scoped>
.page {
  width: 100%;
  max-width: 1600px;
  margin: 0 auto;
  display: grid;
  gap: 18px;
}

.detail-card,
.notice-card {
  padding: 16px 18px;
}

.panel-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.panel-head h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.sub {
  margin: 4px 0 0;
  font-size: 13px;
  color: #909399;
}

.detail-body {
  display: grid;
  grid-template-columns: clamp(240px, 34%, 460px) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.cover {
  aspect-ratio: 4 / 3;
  border-radius: 6px;
  overflow: hidden;
  background: var(--el-color-primary-light-9, #e0edfd);
}

.cover img,
.no-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.no-image {
  display: grid;
  place-items: center;
  color: var(--el-text-color-secondary, #909399);
  font-size: 13px;
}

.info {
  display: grid;
  gap: 14px;
  min-width: 0;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title-row h3 {
  margin: 0;
  font-size: 22px;
  font-weight: 600;
}

.price-row {
  display: flex;
  align-items: baseline;
  gap: 14px;
}

.price {
  color: var(--el-color-primary, #1967e3);
  font-size: 26px;
  font-weight: 700;
}

.price em {
  font-style: normal;
  font-size: 13px;
  font-weight: 400;
  color: #909399;
  margin-left: 2px;
}

.stock {
  font-size: 13px;
  color: #909399;
}

.action-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 6px;
  padding-top: 14px;
  border-top: 1px solid var(--el-border-color-lighter, #ebeef5);
}

.book-btn {
  min-width: 136px;
}

.hint {
  font-size: 13px;
  color: #909399;
}

.notice-card h4 {
  margin: 0 0 10px;
  font-size: 15px;
  font-weight: 600;
}

.notice-card ul {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 8px 28px;
  margin: 0;
  padding-left: 18px;
  color: #606266;
  font-size: 13px;
  line-height: 1.9;
}

@media (max-width: 860px) {
  .detail-body {
    grid-template-columns: 1fr;
  }
}
</style>
