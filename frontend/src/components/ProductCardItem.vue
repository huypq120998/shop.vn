<script setup lang="ts">
import type { ProductCard } from "@/api/types";
import { money } from "@/utils/format";
import ProductImage from "./ProductImage.vue";
import WishlistButton from "./WishlistButton.vue";

defineProps<{ product: ProductCard }>();
</script>

<template>
  <!-- Nút tim nằm NGOÀI link: không được đặt <button> bên trong <a> -->
  <div class="item">
    <router-link :to="{ name: 'product', params: { id: product.id } }" class="link">
      <div class="thumb">
        <ProductImage :src="product.imageUrl" :alt="product.name" />
        <span v-if="product.stock === 0" class="badge">Hết hàng</span>
        <span v-else-if="product.stock <= 5" class="badge low">Chỉ còn {{ product.stock }}</span>
      </div>
      <div class="body">
        <div class="name">{{ product.name }}</div>
        <div class="price">{{ money(product.price) }}</div>
        <div class="meta">
          <span v-if="product.ratingCount > 0">★ {{ product.ratingAvg.toFixed(1) }}</span>
          <span>Đã bán {{ product.soldCount }}</span>
        </div>
      </div>
    </router-link>
    <WishlistButton :product-id="product.id" class="wish" />
  </div>
</template>

<style scoped>
.item {
  position: relative; background: #fff; border-radius: 12px; overflow: hidden;
  border: 1px solid #ebe9e5; transition: box-shadow .15s, transform .15s;
}
.item:hover { box-shadow: 0 6px 20px rgba(0, 0, 0, .08); transform: translateY(-2px); }
.link { display: block; }
.wish { position: absolute; top: 8px; right: 8px; }
.thumb { position: relative; }
.badge {
  position: absolute; top: 8px; left: 8px; background: #374151; color: #fff;
  font-size: 12px; padding: 2px 8px; border-radius: 999px;
}
.badge.low { background: var(--el-color-primary); }
.body { padding: 10px 12px 14px; }
.name {
  font-size: 14px; line-height: 1.4; height: 2.8em; overflow: hidden;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical;
}
.price { margin-top: 6px; font-size: 16px; }
.meta { margin-top: 4px; font-size: 12px; color: var(--shop-muted); display: flex; gap: 10px; }
</style>