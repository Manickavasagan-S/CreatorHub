import { defineConfig, loadEnv } from 'vite';

export default defineConfig(({ mode }) => {
  // '' prefix loads every variable from Frontend/.env, not only VITE_ ones. They stay server-side.
  const env = loadEnv(mode, process.cwd(), '');
  const backend = { target: env.BACKEND_URL || 'http://localhost:8080' };
  return {
    server: {
      // The patterns start with ^ so only real API paths match (not files like /api.js)
      proxy: { '^/api/': backend, '^/uploads/': backend },
    },
  };
});
