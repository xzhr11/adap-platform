import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// 开发环境将 /api 与 /uploads 代理到 Spring Boot，避免跨域与图片 404
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      '/uploads': { target: 'http://127.0.0.1:8080', changeOrigin: true },
      // 实时预警 WebSocket，需单独声明 ws 代理
      '/ws': { target: 'ws://127.0.0.1:8080', ws: true, changeOrigin: true }
    }
  }
})
