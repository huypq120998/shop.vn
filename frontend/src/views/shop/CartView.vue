<script setup lang="ts">
import { Delete } from "@element-plus/icons-vue";
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import ProductImage from "@/components/ProductImage.vue";
import { useCartStore } from "@/stores/cart";
import { FREE_SHIPPING_FROM, money, showError } from "@/utils/format";

const cartStore = useCartStore();
const router = useRouter();
const busy = ref<number | null>(null);

const cart = computed(() => cartStore.cart);
const hasUnavailable = computed(() => cart.value?.items.some((i) => !i.available) ?? false);
const missingForFreeShip = computed(() => Math.max(0, FREE_SHIPPING_FROM - (cart.value?.subtotal ?? 0)));

onMounted(() => cartStore.load().catch(showError));

async function change(productId: number, quantity: number | undefined) {
  if (!quantity) return;
  busy.value = productId;
  try {
    await cartStore.update(productId, quantity);
  } catch (e) {
    showError(e);
  } finally {
    busy.value = null;
  }
}

async function remove(productId: number) {
  busy.value = productId;
  try {
    await cartStore.remove(productId);
  } catch (e) {
    showError(e);
  } finally {
    busy.value = null;
  }
}
</script>

<template>
  <h1 class="page-title">Giỏ hàng</h1>

  <el-empty v-if="cart && cart.items.length === 0" description="Giỏ hàng đang trống">
    <el-button type="primary" @click="router.push({ name: 'products' })">Mua sắm ngay</el-button>
  </el-empty>

  <div v-else-if="cart" class="layout">
    <div class="card list">
      <div v-for="item in cart.items" :key="item.productId" v-loading="busy === item.productId" class="line">
        <router-link :to="{ name: 'product', params: { id: item.productId } }" class="thumb">
          <ProductImage :src="item.imageUrl" :alt="item.name" />
        </router-link>
        <div class="grow">
          <router-link :to="{ name: 'product', params: { id: item.productId } }" class="name">{{ item.name }}</router-link>
          <div class="muted">{{ money(item.price) }}</div>
          <el-text v-if="!item.available" type="danger" size="small">
            {{ item.stock === 0 ? "Đã hết hàng" : `Chỉ còn ${item.stock} sản phẩm, hãy giảm số lượng` }}
          </el-text>
        </div>
        <el-input-number
          :model-value="item.quantity"
          :min="1"
          :max="Math.max(1, Math.min(item.stock, 99))"
          size="small"
          :aria-label="`Số lượng ${item.name}`"
          @change="(v: number | undefined) => change(item.productId, v)"
        />
        <div class="total price">{{ money(item.lineTotal) }}</div>
        <el-button :icon="Delete" circle text :aria-label="`Xóa ${item.name}`" @click="remove(item.productId)" />
      </div>
    </div>

    <aside class="card summary">
      <h3>Tóm tắt</h3>
      <div class="sum-row"><span>Tạm tính ({{ cart.totalQuantity }} sản phẩm)</span><b>{{ money(cart.subtotal) }}</b></div>
      <el-alert v-if="missingForFreeShip > 0" type="warning" :closable="false" class="note">
        Mua thêm {{ money(missingForFreeShip) }} để được miễn phí giao hàng
      </el-alert>
      <el-alert v-else type="success" :closable="false" class="note">Đơn của bạn được miễn phí giao hàng</el-alert>
      <el-button type="primary" size="large" class="full" :disabled="hasUnavailable" @click="router.push({ name: 'checkout' })">
        Tiến hành đặt hàng
      </el-button>
      <p v-if="hasUnavailable" class="muted small">Có sản phẩm không đủ hàng, hãy sửa lại giỏ trước.</p>
    </aside>
  </div>

  <el-skeleton v-else :rows="6" animated />
</template>

<style scoped>
.layout { display: grid; grid-template-columns: 1fr 320px; gap: 20px; align-items: start; }
.list { padding: 4px 20px; }
.line { display: flex; align-items: center; gap: 16px; padding: 16px 0; border-bottom: 1px solid #f0eeea; }
.line:last-child { border-bottom: none; }
.thumb { width: 80px; flex-shrink: 0; border-radius: 8px; overflow: hidden; }
.grow { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 4px; }
.name { font-weight: 600; }
.total { width: 110px; text-align: right; }
.summary h3 { margin: 0 0 16px; }
.sum-row { display: flex; justify-content: space-between; margin-bottom: 12px; }
.note { margin-bottom: 16px; }
.full { width: 100%; }
.small { font-size: 13px; }
@media (max-width: 800px) {
  .layout { grid-template-columns: 1fr; }
  .line { flex-wrap: wrap; }
}
</style>
