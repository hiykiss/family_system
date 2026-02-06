import { createRouter, createWebHistory } from 'vue-router'
import login from '../views/login.vue'
import password_change from '../views/password_change.vue'
import resources_shared from '../views/resources_shared.vue'
import plan_B from '../views/plan_B.vue'
import api from '../api'

const routes = [
  {
    path: '/',
    redirect: '/login'
  },
  {
    path: '/plan_B',
    name: 'plan_B',
    component: plan_B,
    meta: { requiresAuth: true, title: '资源管理' }
  },
  {
    path: '/login',
    name: 'login',
    component: login,
    meta: { requiresAuth: false, title: '登录' }
  },
  {
    path: '/change-password',
    name: 'password_change',
    component: password_change,
    meta: { requiresAuth: false, title: '修改密码' }
  },
  {
    path: '/shared',
    name: 'resources_shared',
    component: resources_shared,
    meta: { requiresAuth: true, title: '共享资源' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})


router.beforeEach(async (to, from, next) => {
  // 设置页面标题
  document.title = to.meta.title ? `${to.meta.title} - 家庭资源系统` : '家庭资源系统'
  
  const token = localStorage.getItem('token')
  const isAuthenticated = token !== null && token !== 'undefined' && token.trim() !== ''
  
  console.log('🔍 路由守卫:', {
    to: to.path,
    hasToken: !!token,
    isAuthenticated
  })
  
  // 情况1: 已登录用户访问登录页
  if (to.name === 'login' && isAuthenticated) {
    console.log('✅ 已登录用户访问登录页，跳转到主页')
    // ✅ 修复：跳转到主页，而不是停留在登录页
    return next('/plan_B')
  }
  
  // 情况2: 访问需要认证的页面
  if (to.meta.requiresAuth) {
    if (!isAuthenticated) {
      console.log('🚫 未登录，跳转到登录页')
      // 避免循环跳转
      if (to.path !== '/login') {
        return next('/login')
      }
      return next()
    } else {
      console.log('✅ 有token，允许访问受保护页面')
      // ✅ 修复：检查token是否即将过期
      const tokenExpiry = localStorage.getItem('token_expiry')
      if (tokenExpiry && Date.now() > parseInt(tokenExpiry)) {
        console.log('⚠️ Token已过期，重新登录')
        localStorage.removeItem('token')
        localStorage.removeItem('user')
        return next('/login')
      }
      return next()
    }
  }
  
  // 情况3: 公开页面
  console.log('✅ 允许访问公开页面')
  next()
})

export default router