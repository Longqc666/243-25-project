<template>
  <div>

    <div v-if="data.user.role === 'ADMIN'"  class="card" style="margin-bottom: 5px;">
      <el-input v-model="data.name" style="width: 300px; margin-right: 10px" placeholder="请输入买家名称查询"></el-input>
      <el-button type="primary" @click="loadByName">查询</el-button>
      <el-button type="info" style="margin: 0 10px" @click="reset">重置</el-button>
    </div>

    <div class="card" style="margin-bottom: 5px">
      <el-table :data="data.tableData" stripe>
        <el-table-column label="买家" prop="customerName"></el-table-column>
        <el-table-column label="物品" prop="flowerName"></el-table-column>
        <el-table-column label="数量" prop="quantity"></el-table-column>
        <el-table-column label="总价" prop="amount"></el-table-column>
        <el-table-column label="时间" prop="time"></el-table-column>
        <el-table-column label="状态" prop="status"></el-table-column>
        <el-table-column label="操作" align="center" width="240">
          <template #default="scope">
            <el-button v-if="data.user.role === 'CUSTOMER'" type="primary" @click="handleEdit(scope.row)">退货</el-button>
            <el-button v-if="data.user.role === 'EMPLOYEE' || data.user.role === 'ADMIN'" type="primary" @click="handleEdit(scope.row)">发货</el-button>
            <el-button v-if="data.user.role === 'ADMIN'" type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card">
      <el-pagination background layout="prev, pager, next" v-model:page-size="data.pageSize" v-model:current-page="data.pageNum" :total="data.total"/>
    </div>

    <el-dialog title="请确认" width="40%" v-model="data.formVisible" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="data.form" label-width="100px" style="padding-right: 50px">
      </el-form>
      <template #footer>
      <span class="dialog-footer">
        <el-button @click="data.formVisible = false">取 消</el-button>
        <el-button type="primary" @click="confirmPurchase">确 认</el-button>
      </span>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import request from "@/utils/request";
import {reactive} from "vue";
import {ElMessageBox, ElMessage} from "element-plus";


const data = reactive({
  pageNum: 1,
  pageSize: 5,
  total: 0,
  formVisible: false,
  form: {},
  tableData: [],
  name: '',
  customerId: 0,
  user: JSON.parse(localStorage.getItem('system-user') || '{}')
})

// 寻找姓名
const loadByName = () => {
  if(data.name === ''){
    data.name = null
    load()
    return;
  }
  request.get('orders/getName',{
    params: {
      name: data.name
    }
  }).then(res => {
    data.customerId = res.data;
    load()
  })
}

// 分页查询
const load = () => {
  let customerId;
  if(data.user.role === 'CUSTOMER'){
    customerId = data.user.id
  }else{
    customerId = data.customerId;
  }
  if(data.name === null){
    customerId = 0;
  }
  request.get('/orders/selectPage', {
    params: {
      pageNum: data.pageNum,
      pageSize: data.pageSize,
      customerId: customerId,
      role: data.user.role,
    }
  }).then(res => {
    data.tableData = res.data?.list
    data.total = res.data?.total
    data.name = '';
  })
}

//更新状态
const confirmPurchase = () => {

  if(data.form.status === '等待中'){
    if(data.user.role === 'CUSTOMER'){
      data.form.status = "已退货"
    }else{
      data.form.status = "已发货"
    }
  }else{
    ElMessage.error('订单已处理')
    data.formVisible = false
    return;
  }
  request.put('/orders/update', data.form).then(res => {
    if (res.code === '200') {
      load()
      ElMessage.success('操作成功')
      data.formVisible = false
    } else {
      ElMessage.error(res.msg)
    }
  })
}


// 编辑
const handleEdit = (row) => {
  data.form = JSON.parse(JSON.stringify(row))
  data.formVisible = true
}


// 删除
const handleDelete = (id) => {
  ElMessageBox.confirm('删除后数据无法恢复，您确定删除吗?', '删除确认', { type: 'warning' }).then(res => {
    request.delete('/orders/deleteById/' + id).then(res => {
      if (res.code === '200') {
        load()
        ElMessage.success('操作成功')
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch(err => {})
}

// 重置
const reset = () => {
  data.name = null
  load()
}


load()
</script>