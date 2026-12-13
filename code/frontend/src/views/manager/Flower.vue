<template>
  <div>
    <div class="card" style="margin-bottom: 5px;">
      <el-input v-model="data.keyword" style="width: 240px; margin-right: 10px" placeholder="按花名搜索"
                clearable @keyup.enter="search"/>
      <el-select v-model="data.status" style="width: 170px; margin-right: 10px" placeholder="全部状态" clearable>
        <el-option label="已上架" value="ON_SHELF"/>
        <el-option label="待上架 / 已下架" value="OFF_SHELF"/>
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button type="info" @click="reset">重置</el-button>
    </div>

    <div v-if="data.user.role === 'CUSTOMER'" class="card">
      <el-empty description="顾客请在「选购花束」页面浏览已上架的花束">
        <el-button type="primary" @click="$router.push('/flowers')">去选购花束</el-button>
      </el-empty>
    </div>

    <div v-else class="card" style="margin-bottom: 5px">
      <div v-if="isEmployee" style="margin-bottom: 12px; display: flex; align-items: center; gap: 12px">
        <el-button type="primary" @click="openCreate">发布花束</el-button>
        <span class="hint">新发布的花束默认“待上架”，点“上架”后顾客才能检索和预订。</span>
      </div>
      <el-table :data="data.tableData" stripe v-loading="data.loading">
        <el-table-column label="图片" width="80">
          <template #default="scope">
            <el-image v-if="scope.row.image" :src="scope.row.image" :preview-src-list="[scope.row.image]"
                      preview-teleported fit="cover" class="thumb"/>
            <span v-else class="no-image">无图</span>
          </template>
        </el-table-column>
        <el-table-column label="花名" prop="name" min-width="130"/>
        <el-table-column v-if="isAdmin" label="所属商家" min-width="120">
          <template #default="scope">{{ scope.row.merchantName || '未归属' }}</template>
        </el-table-column>
        <el-table-column label="花语" prop="meaning" min-width="120" show-overflow-tooltip/>
        <el-table-column label="分类" prop="category" width="90"/>
        <el-table-column label="颜色" prop="color" width="80"/>
        <el-table-column label="场景" prop="occasion" width="90"/>
        <el-table-column label="单价(￥)" prop="price" width="100"/>
        <el-table-column label="可预订" prop="stock" width="90"/>
        <el-table-column label="状态" width="120">
          <template #default="scope">
            <el-tag :type="scope.row.status === 'ON_SHELF' ? 'success' : 'info'" disable-transitions>
              {{ scope.row.status === 'ON_SHELF' ? '已上架' : '待上架 / 已下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" align="center">
          <template #default="scope">
            <template v-if="isEmployee">
              <el-button type="primary" link @click="openEdit(scope.row)">编辑</el-button>
              <el-button v-if="scope.row.status === 'ON_SHELF'" type="warning" link
                         @click="changeShelf(scope.row, false)">下架</el-button>
              <el-button v-else type="success" link @click="changeShelf(scope.row, true)">上架</el-button>
              <el-button type="danger" link @click="remove(scope.row)">删除</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <div v-if="data.user.role !== 'CUSTOMER'" class="card">
      <el-pagination background layout="prev, pager, next" v-model:page-size="data.pageSize"
                     v-model:current-page="data.pageNum" :total="data.total" @current-change="load"/>
    </div>

    <el-dialog :title="data.form.id ? '编辑花束' : '发布花束'" width="620px" v-model="data.formVisible"
               :close-on-click-modal="false" destroy-on-close>
      <el-form ref="formRef" :model="data.form" :rules="data.rules" label-width="110px" style="padding-right: 20px">
        <el-form-item label="花束图片" prop="image">
          <div style="display: flex; align-items: flex-end; gap: 12px">
            <el-image v-if="data.form.image" :src="data.form.image" fit="cover" class="cover"/>
            <el-upload :action="uploadUrl" :headers="uploadHeaders" :show-file-list="false" accept="image/jpeg,image/png"
                       :before-upload="beforeUpload" :on-success="handleImgSuccess" :on-error="handleImgError">
              <el-button type="primary">{{ data.form.image ? '重新上传' : '上传图片' }}</el-button>
            </el-upload>
            <span class="hint">jpg / png，不超过 2MB</span>
          </div>
        </el-form-item>
        <el-form-item label="花名" prop="name">
          <el-input v-model="data.form.name" maxlength="100" show-word-limit placeholder="例如：红玫瑰·初见"/>
        </el-form-item>
        <el-form-item label="花语" prop="meaning">
          <el-input v-model="data.form.meaning" maxlength="255" placeholder="例如：热烈的爱"/>
        </el-form-item>
        <el-form-item label="分类" prop="category">
          <el-select v-model="data.form.category" placeholder="请选择花材分类" style="width: 100%">
            <el-option v-for="item in data.categoryOptions" :key="item" :label="item" :value="item"/>
          </el-select>
        </el-form-item>
        <el-form-item label="颜色" prop="color">
          <el-select v-model="data.form.color" placeholder="请选择颜色（可不选）" clearable style="width: 100%">
            <el-option v-for="item in data.colorOptions" :key="item" :label="item" :value="item"/>
          </el-select>
        </el-form-item>
        <el-form-item label="适用场景" prop="occasion">
          <el-select v-model="data.form.occasion" placeholder="请选择场景（可不选）" clearable style="width: 100%">
            <el-option v-for="item in data.occasionOptions" :key="item" :label="item" :value="item"/>
          </el-select>
        </el-form-item>
        <el-form-item label="节日档期" prop="festival">
          <el-input v-model="data.form.festival" maxlength="128" placeholder="例如：情人节、母亲节（可不填）"/>
        </el-form-item>
        <el-form-item label="单价(￥)" prop="price">
          <el-input-number v-model="data.form.price" :min="0.01" :max="999999.99" :precision="2"
                           :step="10" style="width: 220px"/>
        </el-form-item>
        <el-form-item label="可预订数量" prop="stock">
          <el-input-number v-model="data.form.stock" :min="0" :max="99999" :precision="0"
                           :step="1" style="width: 220px"/>
        </el-form-item>
        <el-form-item label="最早送达" prop="earliestDeliveryDate">
          <el-date-picker v-model="data.form.earliestDeliveryDate" type="date" value-format="YYYY-MM-DD"
                          :disabled-date="disabledDate" placeholder="可不填" style="width: 220px"/>
        </el-form-item>
      </el-form>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="data.formVisible = false">取 消</el-button>
          <el-button type="primary" :loading="data.saving" @click="save">保 存</el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import request from "@/utils/request";
import { authorizationHeaders } from "@/utils/session";
import {computed, reactive, ref} from "vue";
import {ElMessage, ElMessageBox} from "element-plus";

const uploadUrl = import.meta.env.VITE_BASE_URL + '/files/upload'
// 上传接口受登录鉴权保护，el-upload 不走 request.js，需要手动带 Bearer token
const uploadHeaders = authorizationHeaders()
const formRef = ref()

const data = reactive({
  user: readUser(),
  keyword: '',
  status: '',
  pageNum: 1,
  pageSize: 5,
  total: 0,
  tableData: [],
  loading: false,
  formVisible: false,
  saving: false,
  form: {},
  categoryOptions: ['玫瑰', '百合', '向日葵', '郁金香', '康乃馨', '满天星', '绣球', '洋桔梗', '紫罗兰', '其他'],
  colorOptions: ['红色', '白色', '黄色', '粉色', '紫色', '蓝色', '橙色'],
  occasionOptions: ['表白', '道歉', '祝福', '生日', '纪念日', '探望', '商务', '其他'],
  rules: {
    name: [{required: true, message: '请输入花名', trigger: 'blur'}],
    image: [{required: true, message: '请上传花束图片', trigger: 'change'}],
    category: [{required: true, message: '请选择分类', trigger: 'change'}],
    price: [{required: true, message: '请输入单价', trigger: 'blur'}],
    stock: [{required: true, message: '请输入可预订数量', trigger: 'blur'}],
  }
})

const isEmployee = computed(() => data.user.role === 'EMPLOYEE')
const isAdmin = computed(() => data.user.role === 'ADMIN')

function readUser() {
  try {
    return JSON.parse(localStorage.getItem('system-user') || '{}')
  } catch (e) {
    return {}
  }
}

// 分页查询：管理员看全部，商家只看自己的
const load = () => {
  const url = data.user.role === 'ADMIN' ? '/flower/selectPage' : '/flower/my'
  data.loading = true
  request.get(url, {
    params: {
      keyword: data.keyword || undefined,
      status: data.status || undefined,
      pageNum: data.pageNum,
      pageSize: data.pageSize
    }
  }).then(res => {
    if (res.code === '200') {
      data.tableData = res.data?.list || []
      data.total = res.data?.total || 0
    } else {
      ElMessage.error(res.msg)
    }
  }).finally(() => {
    data.loading = false
  })
}

const search = () => {
  data.pageNum = 1
  load()
}

const reset = () => {
  data.keyword = ''
  data.status = ''
  data.pageNum = 1
  load()
}

const openCreate = () => {
  data.form = {price: 99, stock: 10}
  data.formVisible = true
}

const openEdit = (row) => {
  data.form = JSON.parse(JSON.stringify(row))
  if (data.form.earliestDeliveryDate) {
    data.form.earliestDeliveryDate = String(data.form.earliestDeliveryDate).slice(0, 10)
  }
  data.formVisible = true
}

const disabledDate = (date) => {
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return date.getTime() < today.getTime()
}

const beforeUpload = (file) => {
  const allowed = ['image/jpeg', 'image/png']
  if (!allowed.includes(file.type)) {
    ElMessage.error('图片只支持 jpg / png 格式')
    return false
  }
  if (file.size > 2 * 1024 * 1024) {
    ElMessage.error('图片不能超过 2MB')
    return false
  }
  return true
}

const handleImgSuccess = (res) => {
  if (res && res.code === '200') {
    data.form.image = res.data
    ElMessage.success('图片上传成功')
  } else {
    ElMessage.error(res?.msg || '图片上传失败')
  }
}

const handleImgError = () => {
  ElMessage.error('图片上传失败，请检查后端服务')
}

const save = async () => {
  if (!data.form.image) {
    ElMessage.error('请先上传花束图片')
    return
  }
  try {
    await formRef.value.validate()
  } catch (e) {
    return
  }
  const payload = {...data.form, earliestDeliveryDate: data.form.earliestDeliveryDate || null}
  const isUpdate = !!payload.id
  data.saving = true
  const call = isUpdate
      ? request.put('/flower/update', payload)
      : request.post('/flower/add', payload)
  call.then(res => {
    if (res.code === '200') {
      ElMessage.success(isUpdate ? '保存成功' : '发布成功，花束当前为“待上架”')
      data.formVisible = false
      load()
    } else {
      ElMessage.error(res.msg)
    }
  }).finally(() => {
    data.saving = false
  })
}

const changeShelf = (row, publish) => {
  const action = publish ? '上架' : '下架'
  const tip = publish
      ? `上架「${row.name}」后，顾客即可检索并预订。`
      : `下架「${row.name}」后顾客将看不到它，已有订单不受影响。`
  ElMessageBox.confirm(tip, action + '确认', {type: 'warning'}).then(() => {
    request.put(`/flower/${publish ? 'publish' : 'unpublish'}/${row.id}`).then(res => {
      if (res.code === '200') {
        ElMessage.success(action + '成功')
        load()
      } else {
        ElMessage.error(res.msg)
      }
    })
  }).catch(() => {
  })
}

const remove = (row) => {
  ElMessageBox.confirm('删除后无法恢复；已有订单记录的花束不能删除，请改为下架。', '删除确认', {type: 'warning'})
      .then(() => {
        request.delete('/flower/deleteById/' + row.id).then(res => {
          if (res.code === '200') {
            ElMessage.success('删除成功')
            load()
          } else {
            ElMessage.error(res.msg)
          }
        })
      }).catch(() => {
      })
}

if (data.user.role !== 'CUSTOMER') {
  load()
}
</script>

<style scoped>
.hint {
  color: #909399;
  font-size: 13px;
}

.thumb {
  width: 40px;
  height: 40px;
  border-radius: 6px;
}

.no-image {
  color: #c0c4cc;
  font-size: 12px;
}

.cover {
  width: 96px;
  height: 96px;
  border-radius: 6px;
  border: 1px solid #dcdfe6;
  object-fit: cover;
}
</style>
