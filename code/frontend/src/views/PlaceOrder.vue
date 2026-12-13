<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import request from '@/utils/request'

const route = useRoute()
const router = useRouter()

const flower = ref(null)
const loading = ref(false)
const submitting = ref(false)
const loadError = ref('')

const form = reactive({
  quantity: 1,
  deliveryDate: '',
  fulfillmentType: 'SELF_PICKUP'
})

// 幂等键：进入页面生成一次；提交成功后清空，下一次下单重新生成
const idempotencyKey = ref(newKey())

function newKey() {
  if (typeof crypto !== 'undefined' && crypto.randomUUID) return crypto.randomUUID()
  return 'k-' + Date.now() + '-' + Math.random().toString(16).slice(2)
}

function flowerId() {
  const raw = String(route.query.flowerId || '')
  return /^[1-9][0-9]*$/.test(raw) ? Number(raw) : null
}

async function load() {
  const id = flowerId()
  if (!id) {
    loadError.value = '缺少花束编号。'
    return
  }
  loading.value = true
  loadError.value = ''
  try {
    const res = await request.get('/flower/detail/' + id)
    if (res.code !== '200') throw new Error(res.msg || '花束信息读取失败。')
    flower.value = res.data
    if (!flower.value?.bookable) loadError.value = '该花束当前不可预订。'
  } catch (e) {
    loadError.value = e.message || '花束信息读取失败。'
  } finally {
    loading.value = false
  }
}

function today() {
  return new Date().toISOString().slice(0, 10)
}

function validate() {
  const qty = Number(form.quantity)
  if (!Number.isInteger(qty) || qty < 1 || qty > 99) {
    ElMessage.warning('数量应为 1—99 的整数')
    return false
  }
  if (!form.deliveryDate) {
    ElMessage.warning('请选择送达日期')
    return false
  }
  if (form.deliveryDate <= today()) {
    ElMessage.warning('送达日期应晚于今天')
    return false
  }
  return true
}

async function submit() {
  if (submitting.value || !flower.value || !validate()) return
  submitting.value = true
  try {
    const res = await request.post('/orders/place', {
      flowerId: flower.value.id,
      quantity: Number(form.quantity),
      deliveryDate: form.deliveryDate,
      fulfillmentType: form.fulfillmentType,
      idempotencyKey: idempotencyKey.value
    })
    if (res.code !== '200') throw new Error(res.msg || '下单失败')
    ElMessage.success('下单成功，订单号 ' + res.data.orderNo)
    idempotencyKey.value = newKey()
    router.push({ name: 'my-orders' })
  } catch (e) {
    ElMessage.error(e.message || '下单失败，请重试')
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="page">
    <section v-loading="loading" class="card order-card">
      <div class="panel-head">
        <div>
          <h2>预订下单</h2>
          <p class="sub">确认花束与送达信息后提交，提交即扣减库存</p>
        </div>
        <el-button plain @click="router.back()">返回</el-button>
      </div>

      <el-alert v-if="loadError" type="error" :closable="false" show-icon>
        <span>{{ loadError }}　<el-button size="small" @click="load">重试</el-button></span>
      </el-alert>

      <div v-else-if="flower" class="order-body">
        <aside class="summary">
          <div class="summary-head">
            <div class="thumb">
              <img v-if="flower.image" :src="flower.image" :alt="flower.name">
              <span v-else class="no-image">暂无图片</span>
            </div>
            <div class="summary-title">
              <strong>{{ flower.name }}</strong>
              <span class="price">¥{{ Number(flower.price).toFixed(2) }}<em>/束</em></span>
            </div>
          </div>
          <ul class="meta">
            <li><span>剩余量</span><b>{{ flower.stock }} 束</b></li>
            <li><span>商家</span><b>{{ flower.merchantName || '暂未提供' }}</b></li>
            <li><span>最早可送达</span><b>{{ flower.earliestDeliveryDate || '待确认' }}</b></li>
          </ul>
        </aside>

        <div class="form-col">
          <el-form label-width="88px" @submit.prevent>
            <el-form-item label="数量（束）">
              <el-input-number v-model="form.quantity" :min="1" :max="99" controls-position="right" />
            </el-form-item>
            <el-form-item label="送达日期">
              <el-date-picker
                v-model="form.deliveryDate"
                type="date"
                style="width: 220px"
                value-format="YYYY-MM-DD"
                placeholder="明天起 30 天内"
                :disabled-date="(d) => d.getTime() <= Date.now() - 86400000" />
            </el-form-item>
            <el-form-item label="履约方式">
              <el-radio-group v-model="form.fulfillmentType">
                <el-radio label="SELF_PICKUP">自提</el-radio>
                <el-radio label="DELIVERY">配送</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-form>

          <div class="form-footer">
            <div class="total-row">
              <span>合计</span>
              <strong class="total">¥{{ (Number(flower.price) * Number(form.quantity || 0)).toFixed(2) }}</strong>
            </div>
            <div class="footer-actions">
              <el-button @click="router.back()">返回</el-button>
              <el-button type="primary" :loading="submitting" @click="submit">提交预订</el-button>
            </div>
          </div>
          <p class="tip">提交后可在「我的订单」查看订单状态；同一请求重复提交只会生成一笔订单。</p>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.page {
  max-width: 960px;
  margin: 0 auto;
  width: 100%;
}

.order-card {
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

.order-body {
  display: grid;
  grid-template-columns: minmax(240px, 320px) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.summary {
  background: var(--el-fill-color-light, #f5f7fa);
  border-radius: 6px;
  padding: 16px;
  display: grid;
  gap: 14px;
}

.summary-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.thumb {
  width: 64px;
  height: 64px;
  border-radius: 6px;
  overflow: hidden;
  background: var(--el-color-primary-light-9, #e0edfd);
  flex-shrink: 0;
}

.thumb img,
.no-image {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.no-image {
  display: grid;
  place-items: center;
  font-size: 11px;
  color: var(--el-text-color-secondary, #909399);
}

.summary-title {
  display: grid;
  gap: 6px;
  min-width: 0;
}

.summary-title strong {
  font-size: 15px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.price {
  color: var(--el-color-primary, #1967e3);
  font-size: 17px;
  font-weight: 600;
}

.price em {
  font-style: normal;
  font-size: 12px;
  font-weight: 400;
  color: #909399;
  margin-left: 2px;
}

.meta {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  list-style: none;
  font-size: 13px;
}

.meta li {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}

.meta span {
  color: #909399;
}

.meta b {
  font-weight: 500;
  color: #303133;
}

.form-col {
  min-width: 0;
  display: grid;
  gap: 4px;
}

.order-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.form-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding-top: 14px;
  border-top: 1px solid var(--el-border-color-lighter, #ebeef5);
}

.total-row {
  display: flex;
  align-items: baseline;
  gap: 10px;
  color: #606266;
}

.total {
  font-size: 22px;
  color: var(--el-color-primary, #1967e3);
}

.footer-actions {
  display: flex;
  gap: 8px;
}

.tip {
  margin: 10px 0 0;
  font-size: 12px;
  color: #909399;
}

@media (max-width: 760px) {
  .order-body {
    grid-template-columns: 1fr;
  }
}
</style>
