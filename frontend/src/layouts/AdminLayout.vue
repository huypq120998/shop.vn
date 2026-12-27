<script setup lang="ts">
import { Discount, Goods, House, Menu as MenuIcon, Odometer, Tickets } from "@element-plus/icons-vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";

const auth = useAuthStore();
const route = useRoute();
const router = useRouter();

const menu = [
  { name: "admin", label: "Tổng quan", icon: Odometer },
  { name: "admin-orders", label: "Đơn hàng", icon: Tickets },
  { name: "admin-products", label: "Sản phẩm", icon: Goods },
  { name: "admin-categories", label: "Danh mục", icon: MenuIcon },
  { name: "admin-coupons", label: "Mã giảm giá", icon: Discount },
];

async function logout() {
  await auth.logout();
  router.push({ name: "home" });
}
</script>

<template>
  <el-container class="admin">
    <el-aside width="220px" class="aside">
      <div class="logo">Shop<span>VN</span> <small>Quản trị</small></div>
      <el-menu :default-active="String(route.name)" router>
        <el-menu-item v-for="m in menu" :key="m.name" :index="m.name" :route="{ name: m.name }">
          <el-icon><component :is="m.icon" /></el-icon>
          <span>{{ m.label }}</span>
        </el-menu-item>
      </el-menu>
      <router-link to="/" class="back">
        <el-icon><House /></el-icon> Về cửa hàng
      </router-link>
    </el-aside>
    <el-container>
      <el-header class="top">
        <h1>{{ route.meta.title }}</h1>
        <div class="who">
          <span class="muted">{{ auth.user?.email }}</span>
          <el-button text @click="logout">Đăng xuất</el-button>
        </div>
      </el-header>
      <el-main class="content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.admin { min-height: 100vh; }
.aside { background: #fff; border-right: 1px solid #ebe9e5; display: flex; flex-direction: column; }
.aside .el-menu { border-right: none; }
.logo { font-size: 20px; font-weight: 800; padding: 18px 20px; }
.logo span { color: var(--el-color-primary); }
.logo small { font-size: 12px; font-weight: 500; color: var(--shop-muted); margin-left: 4px; }
.back { margin-top: auto; padding: 16px 20px; display: flex; align-items: center; gap: 8px; color: var(--shop-muted); }
.back:hover { color: var(--el-color-primary); }
.top { display: flex; align-items: center; justify-content: space-between; background: #fff; border-bottom: 1px solid #ebe9e5; }
.top h1 { font-size: 20px; margin: 0; }
.who { display: flex; align-items: center; gap: 8px; }
.content { background: var(--shop-bg); }
</style>
