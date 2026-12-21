import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus, { ElMessage } from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import './styles/main.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
// 业务页面较多，统一注册 Element Plus 组件，避免每个页面重复维护组件清单
app.use(ElementPlus)
app.use(router)

let handlingExpired = false

window.addEventListener('auth:unauthorized', () => {
  const auth = useAuthStore()
  auth.logout()

  if (router.currentRoute.value.name === 'login' || handlingExpired) {
    return
  }

  handlingExpired = true
  ElMessage.warning('登录已过期，请重新登录')
  const currentPath = router.currentRoute.value.fullPath
  router
    .replace({
      name: 'login',
      query: currentPath && currentPath !== '/' ? { redirect: currentPath } : {},
    })
    .finally(() => {
      handlingExpired = false
    })
})

app.mount('#app')
