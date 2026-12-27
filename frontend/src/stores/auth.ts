import { defineStore } from "pinia";
import { computed, ref } from "vue";
import { authApi } from "@/api";
import type { User } from "@/api/types";
import { useCartStore } from "./cart";

/**
 * Store (Pinia): dữ liệu dùng chung cho cả app. Ở đây là người đang đăng nhập.
 * Mọi component gọi useAuthStore() đều thấy cùng một user, đổi ở đâu cũng cập nhật mọi nơi.
 */
export const useAuthStore = defineStore("auth", () => {
  const user = ref<User | null>(null);
  const isAdmin = computed(() => user.value?.role === "ADMIN");
  let loading: Promise<void> | null = null;

  /** Hỏi backend "tôi là ai" đúng một lần, lúc mở app. Chưa đăng nhập thì backend trả 401. */
  function ensureLoaded() {
    loading ??= authApi
      .me()
      .then((u) => void (user.value = u))
      .catch(() => void (user.value = null));
    return loading;
  }

  async function login(email: string, password: string) {
    user.value = await authApi.login(email, password);
    useCartStore().load();
  }

  async function register(name: string, email: string, password: string) {
    user.value = await authApi.register(name, email, password);
    useCartStore().load();
  }

  async function logout() {
    await authApi.logout().catch(() => {});
    clear();
  }

  function clear() {
    user.value = null;
    useCartStore().reset();
  }

  return { user, isAdmin, ensureLoaded, login, register, logout, clear };
});
