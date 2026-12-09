<template>
  <div>

    <div class="card" style="margin-bottom: 5px;">
      <el-input v-model="data.name" style="width: 300px; margin-right: 10px" placeholder="请输入名称查询"></el-input>
      <el-button type="primary" @click="load">查询</el-button>
      <el-button type="info" style="margin: 0 10px" @click="reset">重置</el-button>
    </div>

    <div class="card" style="margin-bottom: 5px">
      <div v-if="data.user.role === 'ADMIN'" style="margin-bottom: 10px">
        <el-button type="primary" @click="handleAdd">新增</el-button>
      </div>
      <el-table :data="data.tableData" stripe>
        <el-table-column label="图片">
          <template #default="scope">
            <el-image :src="scope.row.image" style="width: 40px; height: 40px; border-radius: 50%"></el-image>
          </template>
        </el-table-column>
        <el-table-column label="花名" prop="name"></el-table-column>
        <el-table-column label="花语" prop="meaning"></el-table-column>
        <el-table-column label="单价(￥/支)" prop="price"></el-table-column>
        <el-table-column label="库存" prop="stock"></el-table-column>
        <el-table-column label="操作" align="center" width="240">
          <template #default="scope">
            <el-button v-if="data.user.role === 'ADMIN'" type="primary" @click="handleEdit(scope.row)">编辑</el-button>
            <el-button v-if="data.user.role === 'ADMIN'" type="danger" @click="handleDelete(scope.row.id)">删除</el-button>
            <el-button v-if="data.user.role === 'ADMIN'|| data.user.role === 'EMPLOYEE'" type="danger" @click="updateStock(scope.row)">进货</el-button>
            <el-button v-if="data.user.role === 'CUSTOMER'" type="danger" @click="updateStock(scope.row)">购买</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div class="card">
      <el-pagination background layout="prev, pager, next" v-model:page-size="data.pageSize" v-model:current-page="data.pageNum" :total="data.total"/>
    </div>

    <el-dialog title="花朵信息" width="40%" v-model="data.formVisible" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="data.form" label-width="100px" style="padding-right: 50px">
        <el-form-item label="图片" prop="image">
          <el-upload :action="uploadUrl" list-type="picture" :on-success="handleImgSuccess">
            <el-button type="primary">上传图片</el-button>
          </el-upload>
        </el-form-item>
        <el-form-item label="花名" prop="name">
          <el-input v-model="data.form.name" autocomplete="off" />
        </el-form-item>
        <el-form-item label="花语" prop="meaning">
          <el-input v-model="data.form.meaning" autocomplete="off" />
        </el-form-item>
        <el-form-item label="单价" prop="price">
          <el-input v-model="data.form.price" autocomplete="off" />
        </el-form-item>
      </el-form>
      <template #footer>
      <span class="dialog-footer">
        <el-button @click="data.formVisible = false">取 消</el-button>
        <el-button type="primary" @click="save">保 存</el-button>
      </span>
      </template>
    </el-dialog>

    <el-dialog title="数量" width="40%" v-model="data.buyVisible" :close-on-click-modal="false" destroy-on-close>
      <el-form :model="data.buyForm" label-width="100px" style="padding-right: 50px">
        <el-form-item label="购买数量" prop="stock">
          <el-input v-model.number="data.buyForm.stock" autocomplete="off" placeholder="请输入数量"/>
        </el-form-item>
      </el-form>
      <template #footer>
      <span class="dialog-footer">
        <el-button @click="data.buyVisible = false">取 消</el-button>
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

// 文件上传的接口地址
const uploadUrl = import.meta.env.VITE_BASE_URL + '/files/upload'

const data = reactive({
  pageNum: 1,
  pageSize: 5,
  total: 0,
  formVisible: false,
  buyVisible: false,
  form: {},
  buyForm: {},
  tableData: [],
  name: null,
  user: JSON.parse(localStorage.getItem('system-user') || '{}')
})

// 分页查询
const load = () => {
  request.get('/flower/selectPage', {
    params: {
      pageNum: data.pageNum,
      pageSize: data.pageSize,
      name: data.name
    }
  }).then(res => {
    data.tableData = res.data?.list
    data.total = res.data?.total
  })
}

// 新增
const handleAdd = () => {
  data.form = {}
  data.formVisible = true
}

// 编辑
const handleEdit = (row) => {
  data.form = JSON.parse(JSON.stringify(row))
  data.formVisible = true
}

// 改变库存
const updateStock = (row) => {
  data.form = JSON.parse(JSON.stringify(row))
  data.buyVisible = true
}

// 新增保存
const add = () => {
  request.post('/flower/add', data.form).then(res => {
    if (res.code === '200') {
      load()
      ElMessage.success('操作成功')
      data.formVisible = false
    } else {
      ElMessage.error(res.msg)
    }
  })
}

// 编辑保存
const update = () => {
  request.put('/flower/update', data.form).then(res => {
    if (res.code === '200') {
      load()
      ElMessage.success('操作成功')
      data.formVisible = false
    } else {
      ElMessage.error(res.msg)
    }
  })
}

//确认
const confirmPurchase = () => {
  //更新商品信息
  if(data.user.role === 'CUSTOMER' && data.form.stock < data.buyForm.stock){
    ElMessage.error('库存不够')
    return
  }
  if(data.user.role === 'CUSTOMER') {
    data.form.stock -= data.buyForm.stock
  }
  else if(data.user.role === 'ADMIN' || data.user.role === 'EMPLOYEE'){
    data.form.stock += data.buyForm.stock
  }


  request.put('/flower/update', data.form).then(res => {
    if (res.code === '200') {
      load()
      ElMessage.success('购买成功')
      data.buyVisible = false
    } else {
      ElMessage.error(res.msg)
    }
  })
  if(data.user.role === 'CUSTOMER') {
    updateOrders()
  }
}

//更新订单信息
const updateOrders = () => {
  request.post('/orders/add', {
    customerId: data.user.id,
    flowerName: data.form.name,
    quantity: data.buyForm.stock,
    amount: data.buyForm.stock * data.form.price,
  }).then(res => {
    if (res.code === '200') {
      load()
      ElMessage.success('订单更新成功')
    } else {
      ElMessage.error(res.msg)
    }
  })
}

// 弹窗保存
const save = () => {
  // data.form有id就是更新，没有就是新增
  data.form.id ? update() : add()
}

// 删除
const handleDelete = (id) => {
  ElMessageBox.confirm('删除后数据无法恢复，您确定删除吗?', '删除确认', { type: 'warning' }).then(res => {
    request.delete('/flower/deleteById/' + id).then(res => {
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

// 处理文件上传的钩子
const handleImgSuccess = (res) => {
  data.form.image = res.data  // res.data就是文件上传返回的文件路径，获取到路径后赋值表单的属性
}

load()
</script>