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
  router.push({ name: 'place-order', query: { flowerId: flower.value.id } })
}

watch(() => route.params.id, () => {
  if (route.name === 'flower-detail') load()
}, { immediate: true })
onBeforeUnmount(() => pending?.abort())
</script>

<template>
  <div class="storefront">
    <section v-loading="loading" class="card detail-card">
      <div class="toolbar">
        <h2>花束详情</h2>
        <el-button link type="primary" @click="router.push({ name: 'flower-search', query: route.query })">
          返回检索结果
        </el-button>
      </div>

      <el-alert v-if="errorMessage" type="error" :closable="false" show-icon>
        <span>{{ errorMessage }}　<el-button v-if="retryable" size="small" @click="load">重试</el-button></span>
      </el-alert>

      <div v-else-if="flower" class="detail-body">
        <div class="cover">
          <img v-if="flower.image" :src="flower.image" :alt="flower.name">
          <div v-else class="no-image">暂无图片</div>
        </div>
        <div class="info">
          <div class="title-row">
            <h3>{{ flower.name }}</h3>
            <el-tag :type="statusTag.type" effect="light">{{ statusTag.text }}</el-tag>
          </div>
          <el-descriptions :column="1" border size="default">
            <el-descriptions-item label="花语">{{ flower.meaning || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="适用场景">{{ flower.occasion || '未填写' }}</el-descriptions-item>
            <el-descriptions-item label="单价">
              <span class="price">¥{{ Number(flower.price).toFixed(2) }} / 束</span>
            </el-descriptions-item>
            <el-descriptions-item label="剩余量">{{ flower.stock }} 束</el-descriptions-item>
            <el-descriptions-item label="商家">{{ flower.merchantName || '暂未提供' }}</el-descriptions-item>
            <el-descriptions-item label="最早可送达日期">{{ flower.earliestDeliveryDate || '待确认' }}</el-descriptions-item>
          </el-descriptions>

          <el-alert v-if="flower.status === 'SOLD_OUT'" title="该花束已售罄" type="warning" :closable="false" show-icon />
          <el-alert v-else-if="flower.status === 'OFF_SHELF'" title="该花束已下架，暂不可预订。" type="info"
            :closable="false" show-icon />
          <el-alert v-else-if="!bookingAvailable" title="预订入口暂未开放。" type="info" :closable="false" show-icon />

          <div class="action-row">
            <el-button type="primary" size="large" :disabled="!bookingAvailable" @click="book">立即预订</el-button>
            <span class="hint">下单后可在“我的订单”查看订单号与状态。</span>
          </div>

          <div class="notice">
            <h4>预订说明</h4>
            <ul>
              <li>数量按束计，单笔订单 1—99 束；提交后库存按所选数量扣减。</li>
              <li>送达日期需晚于今天；具体可订窗口以组内统一规则（Q-03）为准，未配置时显示“待确认”。</li>
              <li>同一请求键重复提交只生成一单；取消时限与回补规则见 UC-04。</li>
            </ul>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.storefront {
  max-width: 960px;
  margin: 0 auto;
  width: 100%;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.toolbar h2 {
  margin: 0;
  font-size: 18px;
  font-weight: 600;
}

.detail-body {
  display: grid;
  grid-template-columns: minmax(240px, 400px) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.cover img,
.no-image {
  display: block;
  width: 100%;
  aspect-ratio: 4 / 3;
  max-height: 360px;
  object-fit: cover;
  border-radius: 5px;
}

.no-image {
  display: grid;
  place-items: center;
  background: var(--el-color-primary-light-9, #e0edfd);
  color: var(--el-text-color-secondary, #909399);
}

.info {
  display: grid;
  gap: 14px;
}

.title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.title-row h3 {
  margin: 0;
  font-size: 20px;
}

.price {
  color: var(--el-color-primary, #1967e3);
  font-weight: 600;
}

.action-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.hint {
  color: #909399;
  font-size: 13px;
}

.notice {
  background: var(--el-fill-color-light, #f5f7fa);
  border-radius: 5px;
  padding: 12px 16px;
}

.notice h4 {
  margin: 0 0 8px;
  font-size: 14px;
  color: #303133;
}

.notice ul {
  margin: 0;
  padding-left: 18px;
  color: #606266;
  font-size: 13px;
  line-height: 1.8;
}

@media (max-width: 640px) {
  .detail-body {
    grid-template-columns: 1fr;
  }
}
</style>
