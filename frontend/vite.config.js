import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

// Vite dev proxy routes /api/* and /uploads/* through the API Gateway on port 8080
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
