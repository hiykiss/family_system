// main.js
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import store from './store'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import axios from 'axios'
import VueAxios from 'vue-axios'

const app = createApp(App)

// ElementPlus配置
app.use(ElementPlus, {
  size: 'default',
  zIndex: 2000,
  // 添加全局配置，避免属性未定义警告
  locale: {
    // 可以添加中文本地化配置
  }
})
app.use(store)
app.use(router)
app.use(VueAxios, axios)
app.mount('#app')