import {createRouter, createWebHistory} from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      component: () => import('@/views/Manager.vue'),
      redirect: '/home',
      children: [
        { path: 'person', component: () => import('@/views/manager/Person.vue')},
        { path: 'eperson', component: () => import('@/views/manager/EPerson.vue')},
        { path: 'cperson', component: () => import('@/views/manager/CPerson.vue')},
        { path: 'password', component: () => import('@/views/manager/Password.vue')},
        { path: 'home', component: () => import('@/views/manager/Home.vue')},
        { path: 'admin', component: () => import('@/views/manager/Admin.vue')},
        { path: 'employee', component: () => import('@/views/manager/Employee.vue')},
        { path: 'customer', component: () => import('@/views/manager/Customer.vue')},
        { path: 'flower', component: () => import('@/views/manager/Flower.vue')},
        { path: 'orders', component: () => import('@/views/manager/Orders.vue')},
      ]
    },
    { path: '/flowers', name: 'flower-search', component: () => import('@/views/Search.vue') },
    { path: '/flowers/:id', name: 'flower-detail', component: () => import('@/views/FlowerDetail.vue') },
    { path: '/place-order', name: 'place-order', component: () => import('@/views/PlaceOrder.vue') },
    { path: '/my-orders', name: 'my-orders', component: () => import('@/views/MyOrders.vue') },
    { path: '/login', component: () => import('@/views/Login.vue')},
    { path: '/register', component: () => import('@/views/Register.vue')},
  ]
})

export default router
