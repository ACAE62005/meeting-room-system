import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import './styles/theme.css'
import App from './App.vue'
import router from './router'
import { useAppStore } from './store'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
const appStore = useAppStore(pinia)
appStore.initializeFromStorage()
app.use(router)
app.use(ElementPlus)
app.mount('#app')
