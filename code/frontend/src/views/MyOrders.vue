<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'
import { getSession } from '@/utils/session'

const loading = ref(false)
const rows = ref([])
const total = ref(0)
const detailVisible = ref(false)
const detail = ref(null)
const detailLoading = ref(false)
const canceling = ref(false)

const query = reactive({
  status: '',
  pageNum: 1,
  pageSize: 10
})

const STATUS_TEXT = {
  VALID: '有效',
  CANCELLED: '已取消',
  COMPLETED: '已完成'
}

async function load() {
  loading.value = true
  try {
    const res = await request.get('/orders/my', {
      params: {
        status: query.status || undefined,
        pageNum: query.pageNum,
        pageSize: query.pageSize
      }
    })
    if (res.code !== '200') throw new Error(res.msg || '订单读取失败')
    rows.value = res.data?.list || []
    total.value = res.data?.total || 0
  } catch (e) {
    ElMessage.error(e.message || '订单读取失败')
    rows.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.pageNum = 1
  load()
}

async function openDetail(id) {
  detailVisible.value = true
  detailLoading.value = true
  detail.value = null
  try {
    const res = await request.get('/orders/' + id)
    if (res.code !== '200') throw new Error(res.msg || '订单详情读取失败')
    detail.value = res.data
  } catch (e) {
    ElMessage.error(e.message || '订单详情读取失败')
  } finally {
    detailLoading.value = false
  }
}

function statusText(status) {
  return STATUS_TEXT[status] || status
}

async function cancelCurrentOrder() {
  const order = detail.value?.order
  const customerId = getSession()?.user.id
  if (canceling.value || !customerId || !order || order.status !== 'VALID') return
  try {
    await ElMessageBox.confirm('取消后库存会回补，订单保留历史记录。确认取消？', '取消订单', { type: 'warning' })
  } catch {
    return
  }
  if (canceling.value || detail.value?.order !== order || getSession()?.user.id !== customerId) return
  canceling.value = true
  const storageKey = 'order-cancel:' + customerId + ':' + order.id
  try {
    // 断网、超时或刷新后仍用原键，直到服务器确认处理结果。
    let key = sessionStorage.getItem(storageKey)
    if (!key) {
      key = Array.from(crypto.getRandomValues(new Uint8Array(16)),
        byte => byte.toString(16).padStart(2, '0')).join('')
      sessionStorage.setItem(storageKey, key)
    }
    const res = await request.post('/orders/' + order.id + '/cancel', {
      cancelIdempotencyKey: key
    })
    if (['200', '400', '403', '409'].includes(res.code)) sessionStorage.removeItem(storageKey)
    if (res.code !== '200') throw new Error(res.msg || '取消失败')
    ElMessage.success('订单已取消')
    await load()
    if (detailVisible.value && detail.value?.order === order) await openDetail(order.id)
  } catch (e) {
    ElMessage.error(e.response?.data?.msg || (e.isAxiosError ? '暂时无法确认取消结果，请刷新或重试' : e.message) || '取消失败')
  } finally {
    canceling.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="orders">
    <h1>我的订单</h1>

    <div class="bar">
      <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 160px" @change="search">
        <el-option label="有效" value="VALID" />
        <el-option label="已取消" value="CANCELLED" />
        <el-option label="已完成" value="COMPLETED" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="load">刷新</el-button>
    </div>

    <el-table v-loading="loading" :data="rows" stripe style="width: 100%" @row-click="(row) => openDetail(row.id)">
      <el-table-column prop="orderNo" label="订单号" min-width="170" />
      <el-table-column prop="flowerName" label="花束" min-width="140" />
      <el-table-column prop="quantity" label="数量" width="80" />
      <el-table-column label="金额" width="110">
        <template #default="{ row }">¥{{ Number(row.totalAmount).toFixed(2) }}</template>
      </el-table-column>
      <el-table-column prop="deliveryDate" label="送达日期" width="120" />
      <el-table-column label="履约方式" width="100">
        <template #default="{ row }">{{ row.fulfillmentType === 'DELIVERY' ? '配送' : '自提' }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'VALID' ? 'success' : 'info'">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="下单时间" min-width="170" />
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next"
      :total="total"
      :page-size="query.pageSize"
      :current-page="query.pageNum"
      @current-change="(p) => { query.pageNum = p; load() }" />

    <p v-if="!loading && rows.length === 0" class="empty">还没有订单。</p>

    <el-dialog v-model="detailVisible" title="订单详情" width="640px">
      <p v-if="detailLoading">正在读取…</p>
      <div v-else-if="detail">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="订单号">{{ detail.order.orderNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ statusText(detail.order.status) }}</el-descriptions-item>
          <el-descriptions-item label="金额">¥{{ Number(detail.order.totalAmount).toFixed(2) }}</el-descriptions-item>
          <el-descriptions-item label="送达日期">{{ detail.order.deliveryDate }}</el-descriptions-item>
          <el-descriptions-item label="履约方式">
            {{ detail.order.fulfillmentType === 'DELIVERY' ? '配送' : '自提' }}
          </el-descriptions-item>
          <el-descriptions-item label="下单时间">{{ detail.order.createdAt }}</el-descriptions-item>
          <el-descriptions-item label="取消时间">{{ detail.order.cancelledAt || '—' }}</el-descriptions-item>
        </el-descriptions>
        <el-table :data="detail.items" style="margin-top: 16px">
          <el-table-column prop="flowerNameSnapshot" label="花束" min-width="160" />
          <el-table-column prop="quantity" label="数量" width="80" />
          <el-table-column label="单价快照" width="110">
            <template #default="{ row }">¥{{ Number(row.unitPriceSnapshot).toFixed(2) }}</template>
          </el-table-column>
          <el-table-column label="金额" width="110">
            <template #default="{ row }">¥{{ Number(row.amount).toFixed(2) }}</template>
          </el-table-column>
        </el-table>
        <p class="tip">单价为下单时的快照，商家后续改价不影响本单。</p>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关 闭</el-button>
        <el-button v-if="detail?.order?.status === 'VALID'" type="danger" :loading="canceling"
                   @click="cancelCurrentOrder">取消订单</el-button>
      </template>
    </el-dialog>
  </main>
</template>

<style scoped>
.orders { width: 100%; max-width: 1600px; margin: 0 auto; padding: 28px 20px; color: #24352d; }
.orders h1 { font-size: 26px; margin-bottom: 18px; }
.bar { display: flex; gap: 10px; margin-bottom: 14px; }
.pager { margin-top: 16px; justify-content: flex-end; }
.empty { color: #6b7d72; margin-top: 14px; }
.tip { color: #6b7d72; font-size: 13px; margin-top: 10px; }
</style>
