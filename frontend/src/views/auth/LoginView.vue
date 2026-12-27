<script setup lang="ts">
import type { FormInstance, FormRules } from "element-plus";
import { reactive, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import AuthCard from "./AuthCard.vue";

const auth = useAuthStore();
const router = useRouter();
const route = useRoute();
const formRef = ref<FormInstance>();
const form = reactive({ email: "", password: "" });
const loading = ref(false);
const error = ref("");

// Luật kiểm tra ngay trên trình duyệt. Backend vẫn kiểm tra lại (@NotBlank...), vì trình duyệt có thể bị qua mặt.
const rules: FormRules = {
  email: [
    { required: true, message: "Chưa nhập email", trigger: "blur" },
    { type: "email", message: "Email không hợp lệ", trigger: "blur" },
  ],
  password: [{ required: true, message: "Chưa nhập mật khẩu", trigger: "blur" }],
};

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return;
  loading.value = true;
  error.value = "";
  try {
    await auth.login(form.email, form.password);
    const redirect = typeof route.query.redirect === "string" ? route.query.redirect : null;
    router.replace(redirect ?? (auth.isAdmin ? { name: "admin" } : { name: "home" }));
  } catch (e) {
    error.value = e instanceof Error ? e.message : "Có lỗi xảy ra";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <AuthCard title="Đăng nhập" subtitle="Chào mừng bạn quay lại ShopVN">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="submit">
      <el-form-item label="Email" prop="email">
        <el-input v-model="form.email" autocomplete="email" />
      </el-form-item>
      <el-form-item label="Mật khẩu" prop="password">
        <el-input v-model="form.password" type="password" show-password autocomplete="current-password" />
      </el-form-item>
      <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon class="mb" />
      <el-button type="primary" native-type="submit" :loading="loading" class="full">Đăng nhập</el-button>
    </el-form>
    <p class="switch">
      Chưa có tài khoản?
      <router-link :to="{ name: 'register', query: route.query }">Đăng ký</router-link>
    </p>
    <el-alert type="info" :closable="false" class="demo">
      Tài khoản thử: <b>minhanh@shopvn.vn</b> / <b>khach12345</b>. Quản trị: <b>admin@shopvn.vn</b> / <b>admin12345</b>
    </el-alert>
  </AuthCard>
</template>

<style scoped>
.full { width: 100%; }
.mb { margin-bottom: 16px; }
.switch { margin: 20px 0 0; text-align: center; color: var(--shop-muted); }
.switch a { color: var(--el-color-primary); font-weight: 600; }
.demo { margin-top: 20px; }
</style>
