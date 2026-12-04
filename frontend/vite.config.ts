import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  base: process.env.GITHUB_PAGES_BASE || '/',
  plugins: [react(), tailwindcss()],
  server: {
    host: '127.0.0.1',
    port: 5174,
    strictPort: true,
    proxy: {
      // Avoid Windows localhost resolving to IPv6 while Spring listens on IPv4.
      '/api': 'http://127.0.0.1:8081',
    },
  },
});
