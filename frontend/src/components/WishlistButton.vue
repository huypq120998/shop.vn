<script setup lang="ts">
import { computed } from "vue";
import { useRoute, useRouter } from "vue-router";
import { useAuthStore } from "@/stores/auth";
import { useWishlistStore } from "@/stores/wishlist";
import { showError } from "@/utils/format";

const props = withDefaults(defineProps<{ productId: number; size?: number }>(), { size: 34 });

const auth = useAuthStore();
const wishlist = useWishlistStore();
const router = useRouter();
const route = useRoute();

const liked = computed(() => wishlist.has(props.productId));

async function onClick() {
  if (!auth.user) {
    // Chưa đăng nhập: đưa sang trang đăng nhập, xong quay lại đúng trang này
    router.push({ name: "login", query: { redirect: route.fullPath } });
    return;
  }
  try {
    await wishlist.toggle(props.productId);
  } catch (e) {
    showError(e);
  }
}
</script>

<template>
  <button
    type="button"
    class="heart"
    :class="{ liked }"
    :style="{ width: `${size}px`, height: `${size}px` }"
    :aria-label="liked ? 'Bỏ yêu thích' : 'Yêu thích'"
    :aria-pressed="liked"
    @click="onClick"
  >
    <svg viewBox="0 0 24 24" width="18" height="18" aria-hidden="true">
      <path
        d="M20.84 4.61a5.5 5.5 0 0 0-7.78 0L12 5.67l-1.06-1.06a5.5 5.5 0 0 0-7.78 7.78L12 21.23l8.84-8.84a5.5 5.5 0 0 0 0-7.78z"
      />
    </svg>
  </button>
</template>

<style scoped>
.heart {
  flex: none; display: inline-flex; align-items: center; justify-content: center;
  padding: 0; border: 1px solid #e5e2dd; border-radius: 50%; background: #fff; cursor: pointer;
}
.heart svg { fill: none; stroke: #6b7280; stroke-width: 2; transition: fill .15s, stroke .15s; }
.heart:hover svg { stroke: #e11d48; }
.heart.liked svg { fill: #e11d48; stroke: #e11d48; }
</style>