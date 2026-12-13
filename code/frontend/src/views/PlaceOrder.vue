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
  <div class="storefront">
    <section v-loading="loading" class="card order-card">
      <div class="toolbar">
        <h2>预订下单</h2>
        <el-button link type="primary" @click="router.back()">返回</el-button>
      </div>

      <el-alert v-if="loadError" type="error" :closable="false" show-icon>
        <span>{{ loadError }}　<el-button size="small" @click="load">重试</el-button></span>
      </el-alert>

      <div v-else-if="flower" class="order-body">
        <aside class="summary">
          <h3>{{ flower.name }}</h3>
          <dl>
            <dt>单价</dt>
            <dd class="price">¥{{ Number(flower.price).toFixed(2) }} / 束</dd>
            <dt>剩余量</dt>
            <dd>{{ flower.stock }} 束</dd>
            <dt>商家</dt>
            <dd>{{ flower.merchantName || '暂未提供' }}</dd>
            <dt>最早可送达</dt>
            <dd>{{ flower.earliestDeliveryDate || '待确认' }}</dd>
          </dl>
        </aside>

        <div class="form-column">
          <el-form label-width="96px" class="order-form" @submit.prevent>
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
          <p class="tip">提交后可在“我的订单”查看订单号与状态；同一请求重复提交只会生成一单。</p>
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

.order-body {
  display: grid;
  grid-template-columns: minmax(240px, 340px) minmax(0, 1fr);
  gap: 24px;
  align-items: start;
}

.summary {
  background: var(--el-fill-color-light, #f5f7fa);
  border-radius: 5px;
  padding: 16px 18px;
}

.summary h3 {
  margin: 0 0 12px;
  font-size: 18px;
}

.summary dl {
  display: grid;
  grid-template-columns: auto 1fr;
  gap: 8px 14px;
  margin: 0;
}

.summary dt {
  color: #909399;
  font-size: 14px;
}

.summary dd {
  margin: 0;
  font-size: 14px;
}

.price {
  color: var(--el-color-primary, #1967e3);
  font-weight: 600;
}

.total {
  font-size: 20px;
  color: var(--el-color-primary, #1967e3);
}

.order-form {
  padding-top: 4px;
  max-width: 520px;
}

.form-column {
  min-width: 0;
}

.form-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  max-width: 520px;
  margin-top: 4px;
  padding-top: 14px;
  border-top: 1px solid var(--el-border-color-lighter, #ebeef5);
}

.total-row {
  display: flex;
  align-items: baseline;
  gap: 10px;
  color: #606266;
}

.footer-actions {
  display: flex;
  gap: 8px;
}

.tip {
  margin: 14px 0 0;
  color: #909399;
  font-size: 13px;
}

@media (max-width: 640px) {
  .order-body {
    grid-template-columns: 1fr;
  }
}
</style>
