import { defineConfig } from 'vite';
import vue from '@vitejs/plugin-vue';
import { resolve } from 'path';

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': resolve(__dirname, 'src'),
    },
  },
  server: {
    port: 5173,
    host: '0.0.0.0',
    allowedHosts: [
      'frp-bus.com',
      'yd.frp-bus.com',
      'dx.frp-bus.com',
      'lt.frp-bus.com',
    ],
    proxy: {
      '/api': {
        target: 'http://127.0.0.1:19201',
        changeOrigin: true,
        ws: false,
      },
      '/ws': {
        target: 'http://127.0.0.1:19201',
        changeOrigin: true,
        ws: true,
      },
    },
  },
});
