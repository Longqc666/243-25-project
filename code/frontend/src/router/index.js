import {createRouter, createWebHistory} from 'vue-router'
import { getSession } from '@/utils/session'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: () => import('@/views/Manager.vue'),
      meta: { requiresAuth: true },
      redirect: '/home',
      children: [
        { path: 'person', meta: { roles: ['ADMIN'] }, component: () => import('@/views/manager/Person.vue')},
        { path: 'eperson', meta: { roles: ['EMPLOYEE'] }, component: () => import('@/views/manager/EPerson.vue')},
        { path: 'cperson', meta: { roles: ['CUSTOMER'] }, component: () => import('@/views/manager/CPerson.vue')},
        { path: 'password', component: () => import('@/views/manager/Password.vue')},
        { path: 'home', component: () => import('@/views/manager/Home.vue')},
        { path: 'admin', meta: { roles: ['ADMIN'] }, component: () => import('@/views/manager/Admin.vue')},
        { path: 'employee', meta: { roles: ['ADMIN'] }, component: () => import('@/views/manager/Employee.vue')},
        { path: 'customer', meta: { roles: ['ADMIN'] }, component: () => import('@/views/manager/Customer.vue')},
        { path: 'flower', meta: { roles: ['ADMIN', 'EMPLOYEE'] }, component: () => import('@/views/manager/Flower.vue')},
        { path: 'orders', meta: { roles: ['ADMIN', 'EMPLOYEE'] }, component: () => import('@/views/manager/Orders.vue')},
        { path: 'my-orders', name: 'my-orders', meta: { roles: ['CUSTOMER'] }, component: () => import('@/views/MyOrders.vue')},
      ]
    },
    { path: '/flowers', name: 'flower-search', meta: { requiresAuth: true, roles: ['CUSTOMER'] }, component: () => import('@/views/Search.vue') },
    { path: '/flowers/:id', name: 'flower-detail', meta: { requiresAuth: true, roles: ['CUSTOMER'] }, component: () => import('@/views/FlowerDetail.vue') },
    { path: '/place-order', name: 'place-order', meta: { requiresAuth: true, roles: ['CUSTOMER'] }, component: () => import('@/views/PlaceOrder.vue') },
    { path: '/login', component: () => import('@/views/Login.vue')},
    { path: '/register', redirect: '/login' },
  ]
})

router.beforeEach(to => {
  if (!to.meta.requiresAuth) return
  const session = getSession()
  if (!session) {
    const orders = to.name === 'my-orders' || to.path === '/orders'
    return orders ? '/login?returnTo=orders' : '/login'
  }
  if (to.path === '/orders' && session.user.role === 'CUSTOMER') return '/my-orders'
  if (to.meta.roles && !to.meta.roles.includes(session.user.role)) return '/home'
})

// 同一浏览器的另一个标签页退出或更换账号时，丢弃当前页的旧订单和身份。
window.addEventListener('storage', event => {
  if (event.key === 'system-token' || event.key === null) window.location.reload()
})

export default router
