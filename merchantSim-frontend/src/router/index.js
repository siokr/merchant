import { createRouter, createWebHistory } from 'vue-router'
import Home from '../views/Home.vue'
import Shop from '../views/Shop.vue'
import Login from '../views/Login.vue'
import Register from '../views/Register.vue'
import { isLoggedIn } from '../util/auth'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    { path: '/', redirect: '/login' },
    { path: '/home', name: 'home', component: Home, meta: { requiresAuth: true, showTabBar: true } },
    { path: '/shop', name: 'shop', component: Shop, meta: { requiresAuth: true, showTabBar: false } },
    { path: '/login', name: 'login', component: Login },
    { path: '/register', name: 'register', component: Register },
  ]
})

/**
 * 守卫只做「有没有令牌」的快速判断。
 *
 * 令牌是否真的有效由后端裁决：无效时任何接口都会返回 401，
 * util/http.js 的响应拦截器会清理会话并跳回登录页。
 * 因此这里没有（也不应该有）「把 localStorage 里的字符串当身份」的逻辑。
 */
router.beforeEach((to) => {
  const authed = isLoggedIn()

  if (to.meta.requiresAuth && !authed) {
    return { path: '/login' }
  }
  if (to.path === '/login' && authed) {
    return { path: '/home' }
  }
  return true
})

export default router
