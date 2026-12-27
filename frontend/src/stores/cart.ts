import { defineStore } from "pinia";
import { computed, ref } from "vue";
import { cartApi } from "@/api";
import type { Cart } from "@/api/types";

/** Giỏ hàng nằm ở backend. Store chỉ giữ bản mới nhất để hiện số trên biểu tượng giỏ và trang giỏ hàng. */
export const useCartStore = defineStore("cart", () => {
  const cart = ref<Cart | null>(null);
  const count = computed(() => cart.value?.totalQuantity ?? 0);

  async function load() {
    cart.value = await cartApi.get();
  }

  // Mỗi API giỏ hàng đều trả về cả giỏ mới, nên chỉ cần gán lại
  async function add(productId: number, quantity: number) {
    cart.value = await cartApi.add(productId, quantity);
  }

  async function update(productId: number, quantity: number) {
    cart.value = await cartApi.update(productId, quantity);
  }

  async function remove(productId: number) {
    cart.value = await cartApi.remove(productId);
  }

  function reset() {
    cart.value = null;
  }

  return { cart, count, load, add, update, remove, reset };
});
