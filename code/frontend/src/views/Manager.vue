<template>
  <div>
    <div style="height: 60px; background-color: #fff; display: flex; align-items: center; border-bottom: 1px solid #ddd">
      <div style="flex: 1">
        <div style="padding-left: 20px; display: flex; align-items: center">
          <img src="@/assets/imgs/logo.png" alt="" style="width: 40px">
          <div style="font-weight: bold; font-size: 24px; margin-left: 5px">晴天花店</div>
        </div>
      </div>
      <div style="width: fit-content; padding-right: 10px; display: flex; align-items: center;">
        <img style="width: 40px; height: 40px; border-radius: 50%" :src="data.user.avatar || 'https://cube.elemecdn.com/3/7c/3ea6beec64369c2642b92c6726f1epng.png'" alt="">
        <span style="margin-left: 5px">{{ data.user.name }}</span>
      </div>
    </div>

    <div style="display: flex">
      <div style="width: 200px; border-right: 1px solid #ddd; min-height: calc(100vh - 60px)">
        <el-menu
            router
            style="border: none"
            :default-active="router.currentRoute.value.path"
            :default-openeds="['/home', '2', '3']"
        >
          <el-menu-item index="/home">
            <el-icon><HomeFilled /></el-icon>
            <span>系统首页</span>
          </el-menu-item>
          <!-- 商店：商家管理自己的花束/订单；顾客选购；管理员只读查看全部 -->
          <el-sub-menu index="2">
            <template #title>
              <el-icon><Shop /></el-icon>
              <span>商  店</span>
            </template>
            <el-menu-item v-if="data.user.role === 'EMPLOYEE'" index="/flower"><el-icon><ShoppingCart /></el-icon><span>花束管理</span></el-menu-item>
            <el-menu-item v-if="data.user.role === 'ADMIN'" index="/flower"><el-icon><ShoppingCart /></el-icon><span>花束信息</span></el-menu-item>
            <el-menu-item v-if="data.user.role === 'CUSTOMER'" index="/flowers"><el-icon><ShoppingCart /></el-icon><span>选购花束</span></el-menu-item>
            <el-menu-item v-if="data.user.role === 'CUSTOMER'" index="/my-orders"><el-icon><Tickets /></el-icon><span>我的订单</span></el-menu-item>
            <el-menu-item v-if="data.user.role === 'EMPLOYEE'" index="/orders"><el-icon><Tickets /></el-icon><span>本店订单</span></el-menu-item>
            <el-menu-item v-if="data.user.role === 'ADMIN'" index="/orders"><el-icon><Tickets /></el-icon><span>全部订单</span></el-menu-item>
          </el-sub-menu>
          <!-- 管理员只维护商家与用户信息，不介入花束与订单 -->
          <el-sub-menu v-if="data.user.role === 'ADMIN'" index="3">
            <template #title>
              <el-icon><Avatar /></el-icon>
              <span>用户管理</span>
            </template>
            <el-menu-item index="/employee"><el-icon><User /></el-icon><span>商家信息</span></el-menu-item>
            <el-menu-item index="/customer"><el-icon><User /></el-icon><span>顾客信息</span></el-menu-item>
          </el-sub-menu>
          <el-menu-item v-if="data.user.role === 'ADMIN'" index="/person"><el-icon><User /></el-icon><span>个人资料</span></el-menu-item>
          <el-menu-item v-if="data.user.role === 'EMPLOYEE'" index="/eperson"><el-icon><User /></el-icon><span>个人资料</span></el-menu-item>
          <el-menu-item v-if="data.user.role === 'CUSTOMER'" index="/cperson"><el-icon><User /></el-icon><span>个人资料</span></el-menu-item>
          <el-menu-item index="/password">
            <el-icon><Lock /></el-icon>
            <span>修改密码</span>
          </el-menu-item>
          <el-menu-item index="/login" :route="router.currentRoute.value.path" @click="logout">
            <el-icon><SwitchButton /></el-icon>
            <span>退出系统</span>
          </el-menu-item>
        </el-menu>
      </div>

      <div style="flex: 1; width: 0; min-width: 0; background-color: #f8f8ff; padding: 10px">
        <router-view @updateUser="updateUser" />
      </div>
    </div>

  </div>
</template>

<script setup>
import { reactive } from "vue";
import request from "@/utils/request";
import { clearSession, getSession } from "@/utils/session";
import router from "@/router";
import {ElMessage} from "element-plus";

const data = reactive({
  user: getSession()?.user ?? {}
})

const updateUser = () => {
  data.user = getSession()?.user ?? {}
}

const logout = async () => {
  try {
    const response = await request.post('/logout')
    if (response.code === '200') ElMessage.success('退出成功')
  } catch {
    ElMessage.warning('本地会话已清除，服务器退出未确认')
  } finally {
    clearSession()
    await router.replace('/login')
  }
}
</script>

<style scoped>
.el-menu-item.is-active {
  background-color: #e0edfd !important;
}
.el-menu-item:hover {
  color: #1967e3;
}
:deep(th)  {
  color: #333;
}
</style>
