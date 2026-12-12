<template>
  <div class="login-container">
    <div class="login-box">
      <div style="font-weight: bold; font-size: 24px; text-align: center; margin-bottom: 30px; color: #1450aa">晴 天 花 店</div>
      <el-form :model="data.form" ref="formRef" :rules="data.rules" @submit.prevent="login">
        <p v-if="returnToOrders" class="login-hint" role="status">请使用顾客账号登录</p>
        <el-form-item prop="username">
          <el-input :prefix-icon="User" size="large" v-model="data.form.username" placeholder="请输入账号" />
        </el-form-item>
        <el-form-item prop="password">
          <el-input :prefix-icon="Lock" size="large" v-model="data.form.password" placeholder="请输入密码" show-password />
        </el-form-item>
        <el-form-item prop="role">
          <el-select size="large" style="width: 100%" v-model="data.form.role">
            <el-option value="ADMIN" label="管理员"></el-option>
            <el-option value="EMPLOYEE" label="商家"></el-option>
            <el-option value="CUSTOMER" label="顾客"></el-option>
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button size="large" type="primary" native-type="submit" :loading="submitting" style="width: 100%">登 录</el-button>
        </el-form-item>
      </el-form>
    </div>

  </div>
</template>

<script setup>
  import { computed, reactive, ref } from "vue";
  import { User, Lock } from "@element-plus/icons-vue";
  import request from "@/utils/request";
  import { saveSession } from "@/utils/session";
  import {ElMessage} from "element-plus";
  import router from "@/router";

  const data = reactive({
    form: { role: 'CUSTOMER' },
    rules: {
      username: [
        { required: true, message: '请输入账号', trigger: 'blur' },
      ],
      password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
      ],
    }
  })

  const formRef = ref()
  const submitting = ref(false)
  const returnToOrders = computed(() => router.currentRoute.value.query.returnTo === 'orders')

  const login = async () => {
    if (submitting.value) return
    submitting.value = true
    try {
      const valid = await formRef.value.validate().catch(() => false)
      if (!valid) return
      const res = await request.post('/login', data.form)
      if (res.code !== '200') {
        ElMessage.error(res.msg)
        return
      }
      saveSession(res.data)
      ElMessage.success('登录成功')
      const showOrders = returnToOrders.value && res.data.user.role === 'CUSTOMER'
      await router.replace(showOrders ? '/my-orders' : '/home')
    } catch {
      ElMessage.error('登录服务暂时不可用，请稍后重试')
    } finally {
      submitting.value = false
    }
  }

</script>

<style scoped>
.login-container {
  height: 100vh;
  overflow:hidden;
  display: flex;
  justify-content: center;
  align-items: center;
  background-image: url("@/assets/imgs/db.jpg");
  background-size: cover;
}
.login-hint {
  margin-bottom: 16px;
  text-align: center;
  color: #1450aa;
}
.login-box {
  width: 350px;
  padding: 50px 30px;
  border-radius: 5px;
  box-shadow: 0 0 10px rgba(0, 0, 0,.1);
  background-color: rgba(255, 255, 255, .5);
}
</style>
