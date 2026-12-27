import { fileURLToPath, URL } from "node:url";
import vue from "@vitejs/plugin-vue";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: { "@": fileURLToPath(new URL("./src", import.meta.url)) },
  },
  server: {
    port: 5173,
    // Lúc code: trình duyệt gọi /api ở cổng 5173, Vite chuyển tiếp sang Spring Boot ở cổng 8080.
    // Lúc deploy: Spring Boot phục vụ luôn trang Vue, nên cũng cùng một địa chỉ. Không bao giờ dính CORS.
    proxy: { "/api": "http://localhost:8080" },
  },
  build: {
    chunkSizeWarningLimit: 1500,
  },
});
