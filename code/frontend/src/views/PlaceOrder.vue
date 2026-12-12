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
  <main class="place">
    <h1>预订下单</h1>
    <p v-if="loading">正在读取花束信息…</p>
    <div v-else-if="loadError" role="alert">
      <p>{{ loadError }}</p>
      <el-button @click="load">重试</el-button>
    </div>
    <article v-else-if="flower">
      <section class="summary">
        <h2>{{ flower.name }}</h2>
        <p>单价：¥{{ Number(flower.price).toFixed(2) }} / 束</p>
        <p>剩余量：{{ flower.stock }} 束</p>
        <p>商家：{{ flower.merchantName || '暂未提供' }}</p>
      </section>
      <el-form label-width="96px" @submit.prevent>
        <el-form-item label="数量（束）">
          <el-input-number v-model="form.quantity" :min="1" :max="99" />
        </el-form-item>
        <el-form-item label="送达日期">
          <el-date-picker
            v-model="form.deliveryDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="明天起 30 天内"
            :disabled-date="(d) => d.getTime() <= Date.now() - 86400000" />
        </el-form-item>
        <el-form-item label="履约方式">
          <el-radio-group v-model="form.fulfillmentType">
            <el-radio value="SELF_PICKUP">自提</el-radio>
            <el-radio value="DELIVERY">配送</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="合计">
          <strong>¥{{ (Number(flower.price) * Number(form.quantity || 0)).toFixed(2) }}</strong>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">提交预订</el-button>
          <el-button @click="router.back()">返回</el-button>
        </el-form-item>
      </el-form>
      <p class="tip">提交后可在“我的订单”查看订单号与状态；同一请求重复提交只会生成一单。</p>
    </article>
  </main>
</template>

<style scoped>
.place { max-width: 880px; margin: 0 auto; padding: 28px 20px; color: #24352d; }
.place h1 { font-size: 26px; margin-bottom: 18px; }
article { display: grid; grid-template-columns: 1fr 1fr; gap: 28px; }
.summary { background: #f3f8f4; border-radius: 8px; padding: 18px 20px; }
.summary h2 { margin: 0 0 12px; font-size: 20px; }
.summary p { margin: 6px 0; color: #40544a; }
.tip { grid-column: 1 / -1; color: #6b7d72; font-size: 13px; }
@media (max-width: 640px) { article { grid-template-columns: 1fr; } }
</style>
