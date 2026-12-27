<script setup lang="ts">
import { Picture } from "@element-plus/icons-vue";

/** Ảnh sản phẩm. Chưa có ảnh thì hiện khung xám có biểu tượng. */
defineProps<{ src: string | null; alt: string }>();
</script>

<template>
  <img v-if="src" :src="src" :alt="alt" class="product-img" loading="lazy" />
  <div v-else class="product-img placeholder" role="img" :aria-label="alt">
    <el-icon :size="40"><Picture /></el-icon>
  </div>
</template>

<style scoped>
.product-img { width: 100%; aspect-ratio: 1; object-fit: cover; display: block; background: #eee; }
.placeholder { display: grid; place-items: center; color: #b4b0a8; background: linear-gradient(135deg, #f1efeb, #e5e1da); }
</style>
