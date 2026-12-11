import {
  createApp
} from 'vue'

import zhCn from 'element-plus/dist/locale/zh-cn.mjs'

import App from './App.vue'
import router from './router'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import pinia from './stores/index.js'
const app = createApp(App)

app.use(pinia)
app.use(router)



app.use(ElementPlus, {
  locale: zhCn
})
app.mount('#app')
