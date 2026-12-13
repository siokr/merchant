import { createApp } from 'vue'
import App from './App.vue'
import router from './router'

// 👇 引入 Vant 全局样式
import 'vant/lib/index.css'
// 👇 引入 Vant 组件库
import Vant from 'vant'

// 👇 axios 全局配置（baseURL / 超时 / 错误提示）
import './util/http'

import './assets/main.css'

const app = createApp(App)

app.use(router)
// 👇 注册 Vant
app.use(Vant)

app.mount('#app')
