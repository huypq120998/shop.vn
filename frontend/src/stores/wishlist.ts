import { defineStore } from "pinia";
import { ref } from "vue";
import { wishlistApi } from "@/api";

/** Chỉ giữ id các sản phẩm đã thích, để mọi trái tim trên trang biết mình đỏ hay xám. */
export const useWishlistStore = defineStore("wishlist", () => {
  const ids = ref(new Set<number>());

  async function load() {
    ids.value = new Set(await wishlistApi.ids());
  }

  function has(productId: number) {
    return ids.value.has(productId);
  }

  /** Đổi màu tim NGAY, rồi mới gọi API. API lỗi thì trả màu cũ lại. */
  async function toggle(productId: number) {
    const liked = ids.value.has(productId);
    if (liked) ids.value.delete(productId);
    else ids.value.add(productId);
    try {
      if (liked) await wishlistApi.remove(productId);
      else await wishlistApi.add(productId);
    } catch (e) {
      if (liked) ids.value.add(productId);
      else ids.value.delete(productId);
      throw e;
    }
  }

  function reset() {
    ids.value = new Set();
  }

  return { ids, load, has, toggle, reset };
});