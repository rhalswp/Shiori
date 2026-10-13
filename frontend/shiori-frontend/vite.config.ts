import { globalAgent as httpAgent } from 'node:http';
import { globalAgent as httpsAgent } from 'node:https';
import { API_ORIGIN, API_BASE_PATH } from './backend.config';
import { defineConfig, loadEnv } from 'vite';
import react from '@vitejs/plugin-react';
import { fileURLToPath, URL } from 'node:url';
export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, process.cwd(), '');
  const target = env.API_PROXY_TARGET || API_ORIGIN;
  return {
    plugins: [react()],
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    server: {
      port: 5173,
      strictPort: true,
      proxy: {
        [API_BASE_PATH]: {
          target,
          agent: target.startsWith('https://') ? httpsAgent : httpAgent,
          changeOrigin: true,
          cookieDomainRewrite: '',
        },
      },
    },
  };
});
