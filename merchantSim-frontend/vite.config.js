import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [
    vue(),
    // vueDevTools(),  // disabled: floating overlay icon interferes with game UI
  ],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    },
  },
  server: {
    port: 5173, // 前端端口
    proxy: {
      '/api': {
        target: 'http://localhost:8081', // 后端接口地址
        changeOrigin: true, // 允许跨域
        // rewrite: (path) => path.replace(/^\/api/, '') 
        // ⚠️ 注意：上面这行 rewrite 我注释掉了。
        // 因为你的后端 Controller 写的是 @RequestMapping("/api/users")
        // 所以我们需要保留 /api 这个前缀传给后端，不要去掉它。
      }
    }
  }
})