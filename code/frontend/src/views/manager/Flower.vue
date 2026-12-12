<template>
  <div>

    <div class="card" style="margin-bottom: 5px;">
      <el-input v-model="data.name" style="width: 300px; margin-right: 10px" placeholder="请输入名称查询"></el-input>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button type="info" style="margin: 0 10px" @click="reset">重置</el-button>
    </div>

    <div class="card" style="margin-bottom: 5px">
      <el-table :data="data.tableData" stripe>
        <el-table-column label="图片">
          <template #default="scope">
            <el-image :src="scope.row.image" style="width: 40px; height: 40px; border-radius: 50%"></el-image>
          </template>
        </el-table-column>
        <el-table-column label="花名" prop="name"></el-table-column>
        <el-table-column label="花语" prop="meaning"></el-table-column>
        <el-table-column label="单价(元/束)" prop="price"></el-table-column>
        <el-table-column label="库存" prop="stock"></el-table-column>
      </el-table>
    </div>

    <div class="card">
      <el-pagination background layout="prev, pager, next" v-model:page-size="data.pageSize" v-model:current-page="data.pageNum" :total="data.total" @current-change="load"/>
    </div>
  </div>
</template>

<script setup>
import request from '@/utils/request'
import { reactive } from 'vue'
import { ElMessage } from 'element-plus'

const data = reactive({
  pageNum: 1,
  pageSize: 5,
  total: 0,
  tableData: [],
  name: ''
})

const load = async () => {
  const { pageNum, pageSize, name } = data
  try {
    const res = await request.get('/flower/selectPage', { params: { pageNum, pageSize, name } })
    if (res.code !== '200') {
      ElMessage.error(res.msg)
      return
    }
    data.tableData = res.data.list
    data.total = res.data.total
  } catch {
    ElMessage.error('花束列表读取失败，请稍后重试')
  }
}

const search = () => {
  data.pageNum = 1
  load()
}

const reset = () => {
  data.name = ''
  search()
}

load()
</script>
