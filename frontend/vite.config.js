import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'
import vueDevTools from 'vite-plugin-vue-devtools'
export default defineConfig({
  server: {
    host: '0.0.0.0',
    port: 5173,
    
    // 开发代理配置
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
        secure: false
      },
      '/download': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  

  plugins: [
    vue(),
    vueDevTools()
  ],
  
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  }
})