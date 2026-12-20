import { createApp } from 'vue'
import { createPinia } from 'pinia'
import {
  ElButton,
  ElContainer,
  ElEmpty,
  ElForm,
  ElFormItem,
  ElHeader,
  ElInput,
  ElMain,
  ElMenu,
  ElMenuItem,
  ElMessage,
  ElResult,
  ElTag,
} from 'element-plus'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import './styles/main.css'

const app = createApp(App)
const pinia = createPinia()

app.use(pinia)
app.use(router)

const elementComponents = [
  ElButton,
  ElContainer,
  ElEmpty,
  ElForm,
  ElFormItem,
  ElHeader,
  ElInput,
  ElMain,
  ElMenu,
  ElMenuItem,
  ElResult,
  ElTag,
]
elementComponents.forEach((component) => app.use(component))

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
