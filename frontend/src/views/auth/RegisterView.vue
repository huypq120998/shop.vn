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
const form = reactive({ name: "", email: "", password: "", confirm: "" });
const loading = ref(false);
const error = ref("");

const rules: FormRules = {
  name: [{ required: true, message: "Chưa nhập tên", trigger: "blur" }],
  email: [
    { required: true, message: "Chưa nhập email", trigger: "blur" },
    { type: "email", message: "Email không hợp lệ", trigger: "blur" },
  ],
  password: [
    { required: true, message: "Chưa nhập mật khẩu", trigger: "blur" },
    { min: 8, message: "Mật khẩu cần ít nhất 8 ký tự", trigger: "blur" },
  ],
  // Luật tự viết: so với ô mật khẩu
  confirm: [
    {
      validator: (_rule, value, callback) =>
        value === form.password ? callback() : callback(new Error("Hai mật khẩu chưa giống nhau")),
      trigger: "blur",
    },
  ],
};

async function submit() {
  if (!(await formRef.value?.validate().catch(() => false))) return;
  loading.value = true;
  error.value = "";
  try {
    await auth.register(form.name, form.email, form.password);
    const redirect = typeof route.query.redirect === "string" ? route.query.redirect : "/";
    router.replace(redirect);
  } catch (e) {
    error.value = e instanceof Error ? e.message : "Có lỗi xảy ra";
  } finally {
    loading.value = false;
  }
}
</script>

<template>
  <AuthCard title="Tạo tài khoản" subtitle="Mua sắm nhanh hơn, theo dõi đơn hàng dễ hơn">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" size="large" @submit.prevent="submit">
      <el-form-item label="Họ tên" prop="name">
        <el-input v-model="form.name" autocomplete="name" maxlength="100" />
      </el-form-item>
      <el-form-item label="Email" prop="email">
        <el-input v-model="form.email" autocomplete="email" />
      </el-form-item>
      <el-form-item label="Mật khẩu" prop="password">
        <el-input v-model="form.password" type="password" show-password autocomplete="new-password" />
      </el-form-item>
      <el-form-item label="Nhập lại mật khẩu" prop="confirm">
        <el-input v-model="form.confirm" type="password" show-password autocomplete="new-password" />
      </el-form-item>
      <el-alert v-if="error" :title="error" type="error" :closable="false" show-icon class="mb" />
      <el-button type="primary" native-type="submit" :loading="loading" class="full">Đăng ký</el-button>
    </el-form>
    <p class="switch">
      Đã có tài khoản?
      <router-link :to="{ name: 'login', query: route.query }">Đăng nhập</router-link>
    </p>
  </AuthCard>
</template>

<style scoped>
.full { width: 100%; }
.mb { margin-bottom: 16px; }
.switch { margin: 20px 0 0; text-align: center; color: var(--shop-muted); }
.switch a { color: var(--el-color-primary); font-weight: 600; }
</style>
