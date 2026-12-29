<script setup lang="ts">
import { ArrowDown, Search, Setting, ShoppingCart, SwitchButton, Tickets, User } from "@element-plus/icons-vue";
import { ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { useCartStore } from "@/stores/cart";
import { useWishlistStore } from "@/stores/wishlist";

const auth = useAuthStore();
const cart = useCartStore();
const wishlist = useWishlistStore();
const router = useRouter();
const route = useRoute();
const keyword = ref("");

// Đăng nhập rồi thì tải giỏ hàng để hiện số trên biểu tượng
watch(
  () => auth.user,
  (u) => {
    if (u) {
      cart.load().catch(() => {});
      wishlist.load().catch(() => {});
    } else {
      cart.reset();
      wishlist.reset();
    }
  },
  { immediate: true },
);

// Giữ chữ trong ô tìm kiếm khớp với URL
watch(() => route.query.q, (q) => (keyword.value = typeof q === "string" ? q : ""), { immediate: true });

function search() {
  router.push({ name: "products", query: keyword.value.trim() ? { q: keyword.value.trim() } : {} });
}

async function onCommand(command: string) {
  if (command === "logout") {
    await auth.logout();
    router.push({ name: "home" });
  } else {
    router.push({ name: command });
  }
}
</script>

<template>
  <header class="header">
    <div class="container bar">
      <router-link to="/" class="logo">Shop<span>VN</span></router-link>
      <router-link :to="{ name: 'products' }" class="nav-link">Sản phẩm</router-link>
      <form class="search" @submit.prevent="search">
        <el-input v-model="keyword" placeholder="Tìm áo, quần, giày..." :prefix-icon="Search" clearable aria-label="Tìm sản phẩm" />
      </form>
      <router-link :to="{ name: 'cart' }" class="icon-link" aria-label="Giỏ hàng">
        <el-badge :value="cart.count" :hidden="cart.count === 0" :max="99">
          <el-icon :size="24"><ShoppingCart /></el-icon>
        </el-badge>
      </router-link>
      <el-dropdown v-if="auth.user" trigger="click" @command="onCommand">
        <span class="user">
          <el-icon><User /></el-icon>
          <span class="user-name">{{ auth.user.name }}</span>
          <el-icon><ArrowDown /></el-icon>
        </span>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item command="orders" :icon="Tickets">Đơn hàng của tôi</el-dropdown-item>
            <el-dropdown-item v-if="auth.isAdmin" command="admin" :icon="Setting">Trang quản trị</el-dropdown-item>
            <el-dropdown-item command="logout" :icon="SwitchButton" divided>Đăng xuất</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
      <template v-else>
        <router-link :to="{ name: 'login', query: { redirect: route.fullPath } }">
          <el-button type="primary" plain>Đăng nhập</el-button>
        </router-link>
      </template>
    </div>
  </header>

  <main class="container main">
    <router-view />
  </main>

  <footer class="footer">
    <div class="container">
      <strong>ShopVN</strong> · Dự án học tập Spring Boot + Vue 3. Thanh toán là giả lập, không có giao dịch thật.
    </div>
  </footer>
</template>

<style scoped>
.header { background: #fff; border-bottom: 1px solid #ebe9e5; position: sticky; top: 0; z-index: 10; }
.bar { display: flex; align-items: center; gap: 20px; height: 64px; }
.logo { font-size: 24px; font-weight: 800; letter-spacing: -.5px; }
.logo span { color: var(--el-color-primary); }
.nav-link { font-weight: 500; }
.nav-link:hover, .nav-link.router-link-active { color: var(--el-color-primary); }
.search { flex: 1; max-width: 480px; margin-left: auto; }
.icon-link { display: flex; color: var(--shop-ink); padding: 4px; }
.user { display: flex; align-items: center; gap: 6px; cursor: pointer; outline: none; }
.user-name { max-width: 140px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.main { min-height: calc(100vh - 64px - 72px); padding-bottom: 48px; }
.footer { border-top: 1px solid #ebe9e5; background: #fff; padding: 24px 0; font-size: 13px; color: var(--shop-muted); }
@media (max-width: 640px) {
  .bar { gap: 10px; }
  .nav-link, .user-name { display: none; }
  .search { margin-left: 0; }
}
</style>
