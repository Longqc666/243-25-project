<template>
  <section class="card order-list">
    <div class="toolbar">
      <h2>{{ title }}</h2>
      <el-input v-if="role === 'ADMIN'" v-model="customerName" placeholder="所属用户名称" clearable
                style="width: 180px" @keyup.enter="search" @clear="search" />
      <el-select v-model="status" style="width: 136px" aria-label="订单状态" @change="search">
        <el-option label="全部状态" value="" />
        <el-option v-for="(name, value) in orderStates" :key="value" :label="name" :value="value" />
      </el-select>
      <el-button type="primary" @click="search">{{ role === 'ADMIN' ? '查询' : '刷新' }}</el-button>
    </div>

    <el-alert v-if="error" :title="error" type="error" :closable="false" />
    <el-table v-else v-loading="loading" :data="rows" stripe empty-text="暂无订单" row-key="id">
      <el-table-column label="订单号" min-width="156">
        <template #default="{ row }">{{ row.orderNo || '历史订单 ' + row.id }}</template>
      </el-table-column>
      <el-table-column v-if="role !== 'CUSTOMER'" prop="customerName"
                       :label="role === 'ADMIN' ? '所属用户' : '买家'" min-width="100" />
      <el-table-column prop="flowerName" label="花束" min-width="120" />
      <el-table-column prop="quantity" label="数量（束）" width="100" />
      <el-table-column label="金额" width="115">
        <template #default="{ row }">{{ money(row.amount) }}</template>
      </el-table-column>
      <el-table-column prop="deliveryDate" label="送达日期" min-width="116" />
      <el-table-column label="下单时间" min-width="125">
        <template #default="{ row }">{{ displayTime(row.time) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="98">
        <template #default="{ row }">
          <el-tag :type="row.status === 'VALID' ? 'success' : 'info'">{{ orderStates[row.status] || row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="取消时间" min-width="125">
        <template #default="{ row }">{{ displayTime(row.cancelledAt) }}</template>
      </el-table-column>
    </el-table>
    <el-pagination v-if="total > pageSize" background layout="prev, pager, next" :page-size="pageSize"
                   :current-page="page" :total="total" @current-change="load" />
  </section>
</template>

<script setup>
import { ref } from 'vue'
import { getSession } from '@/utils/session'
import request from '@/utils/request'
import { displayTime, money, orderStates } from '@/utils/order'

const role = getSession().user.role
const title = { CUSTOMER: '我的订单', ADMIN: '全部订单', EMPLOYEE: '本店订单' }[role]
const status = ref('')
const customerName = ref('')
const pageSize = 10
const page = ref(1)
const total = ref(0)
const rows = ref([])
const loading = ref(false)
const error = ref('')
let latest = 0

async function load(pageNum) {
  const call = ++latest
  loading.value = true
  error.value = ''
  try {
    const res = await request.get('/orders/selectPage', {
      params: { pageNum, pageSize, status: status.value || undefined, customerName: customerName.value.trim() || undefined }
    })
    if (call !== latest) return
    if (res.code !== '200') throw new Error(res.msg)
    rows.value = res.data.list
    page.value = pageNum
    total.value = res.data.total
  } catch {
    if (call !== latest) return
    rows.value = []
    total.value = 0
    error.value = '订单读取失败，请刷新重试'
  } finally {
    if (call === latest) loading.value = false
  }
}

function search() {
  load(1)
}

search()
</script>

<style scoped>
.order-list { padding: 20px; }
.order-list :deep(.cell) { word-break: normal; overflow-wrap: anywhere; }
.toolbar { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; margin-bottom: 18px; }
h2 { margin: 0 auto 0 0; font-size: 20px; }
.el-pagination { margin-top: 18px; justify-content: end; }
</style>
