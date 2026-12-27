import "element-plus/dist/index.css";
import "./styles/main.css";
import ElementPlus, { ElMessage } from "element-plus";
import vi from "element-plus/es/locale/lang/vi";
import { createPinia } from "pinia";
import { createApp } from "vue";
import App from "./App.vue";
import { authApi } from "./api";
import { setUnauthorizedHandler } from "./api/http";
import router from "./router";
import { useAuthStore } from "./stores/auth";

const app = createApp(App);
app.use(createPinia()); // Pinia phải cài TRƯỚC router, vì router dùng store trong lúc kiểm tra quyền
app.use(router);
app.use(ElementPlus, { locale: vi }); // chữ có sẵn của Element Plus (phân trang, lịch...) bằng tiếng Việt

// Token hết hạn giữa chừng: xóa thông tin đăng nhập, đưa về trang đăng nhập nếu trang đang xem cần đăng nhập
setUnauthorizedHandler(() => {
  const auth = useAuthStore();
  if (!auth.user) return;
  auth.clear();
  authApi.logout().catch(() => {});
  ElMessage.warning("Phiên đăng nhập đã hết, hãy đăng nhập lại");
  const current = router.currentRoute.value;
  if (current.meta.requiresAuth) router.push({ name: "login", query: { redirect: current.fullPath } });
});

app.mount("#app");
