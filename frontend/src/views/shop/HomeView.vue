<script setup lang="ts">
import { Box, RefreshLeft, Van, Wallet } from "@element-plus/icons-vue";
import { onMounted, ref } from "vue";
import { shopApi } from "@/api";
import type { Category, ProductCard } from "@/api/types";
import ProductCardItem from "@/components/ProductCardItem.vue";
import ProductImage from "@/components/ProductImage.vue";
import { showError } from "@/utils/format";

const categories = ref<Category[]>([]);
const bestSellers = ref<ProductCard[]>([]);
const newest = ref<ProductCard[]>([]);
const loading = ref(true);

// Gọi 3 API cùng lúc, đợi cả 3 xong (Promise.all), nhanh hơn gọi lần lượt
onMounted(async () => {
  try {
    const [cats, best, latest] = await Promise.all([
      shopApi.categories(),
      shopApi.products({ sort: "best_selling", size: 8 }),
      shopApi.products({ sort: "newest", size: 8 }),
    ]);
    categories.value = cats;
    bestSellers.value = best.items;
    newest.value = latest.items;
  } catch (e) {
    showError(e);
  } finally {
    loading.value = false;
  }
});

const perks = [
  { icon: Van, title: "Miễn phí giao hàng", text: "Cho đơn từ 500.000đ" },
  { icon: RefreshLeft, title: "Đổi trả 7 ngày", text: "Nếu sản phẩm lỗi" },
  { icon: Wallet, title: "Thanh toán linh hoạt", text: "Khi nhận hàng hoặc chuyển khoản" },
  { icon: Box, title: "Đóng gói cẩn thận", text: "Kiểm tra trước khi gửi" },
];
</script>

<template>
  <section class="hero">
    <div class="hero-text">
      <p class="eyebrow">Bộ sưu tập mới</p>
      <h1>Thời trang mỗi ngày,<br />giá dễ chịu</h1>
      <p class="muted">Áo, quần, giày và phụ kiện chọn lọc. Nhập mã <b>GIAM10</b> giảm 10% cho đơn từ 300.000đ.</p>
      <router-link :to="{ name: 'products' }">
        <el-button type="primary" size="large">Mua sắm ngay</el-button>
      </router-link>
    </div>
    <div class="hero-pics">
      <router-link v-for="p in bestSellers.slice(0, 3)" :key="p.id" :to="{ name: 'product', params: { id: p.id } }" class="pic">
        <ProductImage :src="p.imageUrl" :alt="p.name" />
      </router-link>
    </div>
  </section>

  <div class="perks">
    <div v-for="perk in perks" :key="perk.title" class="perk">
      <el-icon :size="26" color="var(--el-color-primary)"><component :is="perk.icon" /></el-icon>
      <div>
        <div class="perk-title">{{ perk.title }}</div>
        <div class="muted small">{{ perk.text }}</div>
      </div>
    </div>
  </div>

  <div class="section-head"><h2>Danh mục</h2></div>
  <div class="cats">
    <router-link v-for="c in categories" :key="c.id" :to="{ name: 'products', query: { categoryId: c.id } }" class="cat">
      <span>{{ c.name }}</span>
      <small class="muted">{{ c.productCount }} sản phẩm</small>
    </router-link>
  </div>

  <div class="section-head">
    <h2>Bán chạy</h2>
    <router-link :to="{ name: 'products', query: { sort: 'best_selling' } }" class="more">Xem tất cả →</router-link>
  </div>
  <el-skeleton v-if="loading" :rows="6" animated />
  <div class="grid-products">
    <ProductCardItem v-for="p in bestSellers" :key="p.id" :product="p" />
  </div>

  <div class="section-head">
    <h2>Hàng mới về</h2>
    <router-link :to="{ name: 'products' }" class="more">Xem tất cả →</router-link>
  </div>
  <div class="grid-products">
    <ProductCardItem v-for="p in newest" :key="p.id" :product="p" />
  </div>
</template>

<style scoped>
.hero {
  margin-top: 24px; border-radius: 20px; padding: 40px; display: grid; gap: 32px;
  grid-template-columns: 1.1fr 1fr; align-items: center;
  background: linear-gradient(120deg, #fff4ec 0%, #fbe3d3 100%);
}
.eyebrow { color: var(--el-color-primary); font-weight: 700; text-transform: uppercase; font-size: 13px; letter-spacing: 1px; margin: 0; }
.hero h1 { font-size: 42px; line-height: 1.15; margin: 8px 0 12px; }
.hero-text p.muted { font-size: 16px; margin: 0 0 24px; max-width: 420px; }
.hero-pics { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.pic { border-radius: 14px; overflow: hidden; box-shadow: 0 8px 24px rgba(160, 70, 20, .12); }
.pic:first-child { grid-row: span 2; align-self: center; }
.perks { display: grid; grid-template-columns: repeat(4, 1fr); gap: 12px; margin-top: 16px; }
.perk { display: flex; gap: 12px; align-items: center; background: #fff; border: 1px solid #ebe9e5; border-radius: 12px; padding: 14px 16px; }
.perk-title { font-weight: 600; }
.small { font-size: 13px; }
.cats { display: grid; grid-template-columns: repeat(auto-fill, minmax(200px, 1fr)); gap: 12px; }
.cat {
  background: #fff; border: 1px solid #ebe9e5; border-radius: 12px; padding: 18px; display: flex;
  flex-direction: column; gap: 4px; font-weight: 600; transition: border-color .15s;
}
.cat:hover { border-color: var(--el-color-primary); color: var(--el-color-primary); }
.more { color: var(--el-color-primary); font-weight: 600; }
@media (max-width: 900px) {
  .hero { grid-template-columns: 1fr; padding: 28px; }
  .hero h1 { font-size: 32px; }
  .perks { grid-template-columns: 1fr 1fr; }
}
</style>
