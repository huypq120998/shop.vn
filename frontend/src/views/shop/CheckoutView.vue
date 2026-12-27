<script setup lang="ts">
import type { FormInstance, FormRules } from "element-plus";
import { computed, onMounted, reactive, ref } from "vue";
import { useRouter } from "vue-router";
import { cartApi, orderApi } from "@/api";
import type { CouponCheck, PaymentMethod } from "@/api/types";
import ProductImage from "@/components/ProductImage.vue";
import { useAuthStore } from "@/stores/auth";
import { useCartStore } from "@/stores/cart";
import { FREE_SHIPPING_FROM, money, PAYMENT, SHIPPING_FEE, showError } from "@/utils/format";

const auth = useAuthStore();
const cartStore = useCartStore();
const router = useRouter();
const formRef = ref<FormInstance>();
const placing = ref(false);

// Điền sẵn thông tin của lần đặt hàng trước
const form = reactive({
  recipientName: auth.user?.name ?? "",
  phone: auth.user?.phone ?? "",
  address: auth.user?.address ?? "",
  note: "",
  paymentMethod: "COD" as PaymentMethod,
});

const couponInput = ref("");
const coupon = ref<CouponCheck | null>(null);
const checkingCoupon = ref(false);

const rules: FormRules = {
  recipientName: [{ required: true, message: "Chưa nhập tên người nhận", trigger: "blur" }],
  phone: [
    { required: true, message: "Chưa nhập số điện thoại", trigger: "blur" },
    { pattern: /^0\d{9}$/, message: "Số điện thoại gồm 10 số, bắt đầu bằng 0", trigger: "blur" },
  ],
  address: [{ required: true, message: "Chưa nhập địa chỉ", trigger: "blur" }],
};

const cart = computed(() => cartStore.cart);
const subtotal = computed(() => cart.value?.subtotal ?? 0);
const shipping = computed(() => (subtotal.value >= FREE_SHIPPING_FROM ? 0 : SHIPPING_FEE));
const discount = computed(() => coupon.value?.discount ?? 0);
const total = computed(() => subtotal.value - discount.value + shipping.value);

onMounted(async () => {
  await cartStore.load().catch(showError);
  if (cartStore.cart?.items.length === 0) router.replace({ name: "cart" });
});

/** Hỏi backend mã có dùng được không và giảm bao nhiêu. Lúc đặt hàng backend vẫn kiểm tra lại. */
async function applyCoupon() {
  if (!couponInput.value.trim()) return;
  checkingCoupon.value = true;
  try {
    coupon.value = await cartApi.checkCoupon(couponInput.value.trim());
  } catch (e) {
    coupon.value = null;
    showError(e);
  } finally {
    checkingCoupon.value = false;
  }
}

async function placeOrder() {
  if (!(await formRef.value?.validate().catch(() => false))) return;
  placing.value = true;
  try {
    const order = await orderApi.place({ ...form, couponCode: coupon.value?.code ?? null });
    cartStore.reset();
    cartStore.load().catch(() => {});
    router.replace({ name: "order", params: { id: order.id }, query: { new: "1" } });
  } catch (e) {
    showError(e);
    cartStore.load().catch(() => {}); // kho có thể vừa đổi, tải lại giỏ để thấy số mới
  } finally {
    placing.value = false;
  }
}
</script>

<template>
  <h1 class="page-title">Thanh toán</h1>
  <div v-if="cart" class="layout">
    <div class="left">
      <div class="card">
        <h3>Thông tin giao hàng</h3>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <div class="two">
            <el-form-item label="Người nhận" prop="recipientName">
              <el-input v-model="form.recipientName" maxlength="100" autocomplete="name" />
            </el-form-item>
            <el-form-item label="Số điện thoại" prop="phone">
              <el-input v-model="form.phone" maxlength="10" autocomplete="tel" />
            </el-form-item>
          </div>
          <el-form-item label="Địa chỉ" prop="address">
            <el-input v-model="form.address" maxlength="500" placeholder="Số nhà, đường, phường/xã, quận/huyện, tỉnh/thành" autocomplete="street-address" />
          </el-form-item>
          <el-form-item label="Ghi chú">
            <el-input v-model="form.note" type="textarea" :rows="2" maxlength="500" placeholder="Ví dụ: giao giờ hành chính" />
          </el-form-item>
        </el-form>
      </div>

      <div class="card">
        <h3>Cách thanh toán</h3>
        <el-radio-group v-model="form.paymentMethod" class="pay">
          <el-radio value="COD" border>{{ PAYMENT.COD }}</el-radio>
          <el-radio value="BANK_TRANSFER" border>{{ PAYMENT.BANK_TRANSFER }} (giả lập)</el-radio>
        </el-radio-group>
      </div>
    </div>

    <aside class="card summary">
      <h3>Đơn hàng ({{ cart.totalQuantity }} sản phẩm)</h3>
      <div v-for="item in cart.items" :key="item.productId" class="item">
        <div class="thumb"><ProductImage :src="item.imageUrl" :alt="item.name" /></div>
        <div class="grow">
          <div>{{ item.name }}</div>
          <div class="muted">x{{ item.quantity }}</div>
        </div>
        <div>{{ money(item.lineTotal) }}</div>
      </div>

      <div class="coupon">
        <el-input v-model="couponInput" placeholder="Mã giảm giá" :disabled="!!coupon" aria-label="Mã giảm giá" @keyup.enter="applyCoupon" />
        <el-button v-if="!coupon" :loading="checkingCoupon" @click="applyCoupon">Áp dụng</el-button>
        <el-button v-else text type="danger" @click="(coupon = null), (couponInput = '')">Bỏ mã</el-button>
      </div>
      <el-text v-if="coupon" type="success" size="small">Đã áp dụng mã {{ coupon.code }}</el-text>

      <div class="sum-row"><span>Tạm tính</span><span>{{ money(subtotal) }}</span></div>
      <div v-if="discount" class="sum-row"><span>Giảm giá</span><span class="green">−{{ money(discount) }}</span></div>
      <div class="sum-row"><span>Phí giao hàng</span><span>{{ shipping ? money(shipping) : "Miễn phí" }}</span></div>
      <el-divider />
      <div class="sum-row total"><span>Tổng cộng</span><span class="price">{{ money(total) }}</span></div>
      <el-button type="primary" size="large" class="full" :loading="placing" @click="placeOrder">Đặt hàng</el-button>
    </aside>
  </div>
  <el-skeleton v-else :rows="8" animated />
</template>

<style scoped>
.layout { display: grid; grid-template-columns: 1fr 380px; gap: 20px; align-items: start; }
.left { display: flex; flex-direction: column; gap: 20px; }
h3 { margin: 0 0 16px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.pay { display: flex; flex-direction: column; align-items: stretch; gap: 10px; }
.pay .el-radio { margin-right: 0; height: 44px; }
.item { display: flex; gap: 12px; align-items: center; margin-bottom: 12px; font-size: 14px; }
.thumb { width: 52px; border-radius: 6px; overflow: hidden; flex-shrink: 0; }
.grow { flex: 1; }
.coupon { display: flex; gap: 8px; margin: 16px 0 6px; }
.sum-row { display: flex; justify-content: space-between; margin-top: 12px; }
.total { font-size: 18px; font-weight: 700; margin-top: 0; }
.green { color: var(--el-color-success); }
.full { width: 100%; margin-top: 16px; }
@media (max-width: 860px) {
  .layout, .two { grid-template-columns: 1fr; }
}
</style>
