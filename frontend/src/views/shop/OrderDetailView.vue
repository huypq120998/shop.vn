<script setup lang="ts">
import { ElMessage, ElMessageBox } from "element-plus";
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { orderApi } from "@/api";
import type { OrderDetail } from "@/api/types";
import OrderStatusTag from "@/components/OrderStatusTag.vue";
import ProductImage from "@/components/ProductImage.vue";
import { dateTime, money, PAYMENT, showError } from "@/utils/format";

const route = useRoute();
const router = useRouter();
const order = ref<OrderDetail | null>(null);
const notFound = ref(false);
const payOpen = ref(false);
const busy = ref(false);

const isNew = computed(() => route.query.new === "1");
const steps = ["PENDING", "CONFIRMED", "SHIPPING", "DELIVERED"] as const;
const activeStep = computed(() => {
  if (!order.value) return 0;
  const i = steps.indexOf(order.value.status as (typeof steps)[number]);
  return order.value.status === "DELIVERED" ? steps.length : i;
});
const needPayment = computed(
  () => order.value?.paymentMethod === "BANK_TRANSFER" && !order.value.paid && order.value.status !== "CANCELLED",
);

watch(
  () => route.params.id,
  async (id) => {
    try {
      order.value = await orderApi.get(Number(id));
    } catch {
      notFound.value = true;
    }
  },
  { immediate: true },
);

async function cancel() {
  const answer = await ElMessageBox.prompt("Cho shop biết lý do hủy nhé (không bắt buộc)", "Hủy đơn hàng", {
    confirmButtonText: "Hủy đơn",
    cancelButtonText: "Giữ lại",
    inputPlaceholder: "Ví dụ: đặt nhầm size",
    confirmButtonClass: "el-button--danger",
  }).catch(() => null);
  if (!answer || !order.value) return;
  busy.value = true;
  try {
    order.value = await orderApi.cancel(order.value.id, answer.value ?? "");
    ElMessage.success("Đã hủy đơn hàng");
  } catch (e) {
    showError(e);
  } finally {
    busy.value = false;
  }
}

async function pay() {
  if (!order.value) return;
  busy.value = true;
  try {
    order.value = await orderApi.pay(order.value.id);
    payOpen.value = false;
    ElMessage.success("Đã ghi nhận thanh toán");
  } catch (e) {
    showError(e);
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <el-result v-if="notFound" icon="warning" title="Không tìm thấy đơn hàng">
    <template #extra><el-button @click="router.push({ name: 'orders' })">Về danh sách đơn</el-button></template>
  </el-result>

  <template v-else-if="order">
    <el-result v-if="isNew" icon="success" title="Đặt hàng thành công!" :sub-title="`Mã đơn của bạn là #${order.id}. Shop sẽ sớm xác nhận đơn.`" class="done" />

    <div class="title-row">
      <h1 class="page-title">Đơn hàng #{{ order.id }}</h1>
      <OrderStatusTag :status="order.status" />
    </div>

    <el-alert v-if="needPayment" type="warning" :closable="false" show-icon class="mb">
      <template #title>
        Đơn chuyển khoản chưa được thanh toán.
        <el-button type="primary" size="small" class="ml" @click="payOpen = true">Thanh toán ngay</el-button>
      </template>
    </el-alert>

    <div class="card mb">
      <el-alert v-if="order.status === 'CANCELLED'" title="Đơn hàng đã hủy" type="info" :closable="false" show-icon />
      <el-steps v-else :active="activeStep" finish-status="success" align-center>
        <el-step title="Chờ xác nhận" />
        <el-step title="Đã xác nhận" />
        <el-step title="Đang giao" />
        <el-step title="Đã giao" />
      </el-steps>
    </div>

    <div class="layout">
      <div class="card">
        <h3>Sản phẩm</h3>
        <div v-for="(item, i) in order.items" :key="i" class="item">
          <div class="thumb"><ProductImage :src="item.imageUrl" :alt="item.productName" /></div>
          <div class="grow">
            <router-link v-if="item.productId" :to="{ name: 'product', params: { id: item.productId } }">{{ item.productName }}</router-link>
            <span v-else>{{ item.productName }}</span>
            <div class="muted">{{ money(item.unitPrice) }} x {{ item.quantity }}</div>
          </div>
          <div>{{ money(item.lineTotal) }}</div>
        </div>
        <el-divider />
        <div class="sum-row"><span>Tạm tính</span><span>{{ money(order.subtotal) }}</span></div>
        <div v-if="order.discount" class="sum-row"><span>Giảm giá ({{ order.couponCode }})</span><span>−{{ money(order.discount) }}</span></div>
        <div class="sum-row"><span>Phí giao hàng</span><span>{{ order.shippingFee ? money(order.shippingFee) : "Miễn phí" }}</span></div>
        <div class="sum-row total"><span>Tổng cộng</span><span class="price">{{ money(order.total) }}</span></div>
      </div>

      <div class="side">
        <div class="card">
          <h3>Giao đến</h3>
          <el-descriptions :column="1" size="small">
            <el-descriptions-item label="Người nhận">{{ order.recipientName }}</el-descriptions-item>
            <el-descriptions-item label="Điện thoại">{{ order.phone }}</el-descriptions-item>
            <el-descriptions-item label="Địa chỉ">{{ order.address }}</el-descriptions-item>
            <el-descriptions-item v-if="order.note" label="Ghi chú">{{ order.note }}</el-descriptions-item>
            <el-descriptions-item label="Thanh toán">
              {{ PAYMENT[order.paymentMethod] }}
              <el-tag :type="order.paid ? 'success' : 'info'" size="small">{{ order.paid ? "Đã trả" : "Chưa trả" }}</el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </div>
        <div class="card">
          <h3>Lịch sử</h3>
          <el-timeline>
            <el-timeline-item v-for="(e, i) in [...order.events].reverse()" :key="i" :timestamp="dateTime(e.createdAt)" :type="i === 0 ? 'primary' : undefined">
              {{ e.statusLabel }}<span v-if="e.note" class="muted"> · {{ e.note }}</span>
            </el-timeline-item>
          </el-timeline>
        </div>
        <el-button v-if="order.canCancel" type="danger" plain :loading="busy" @click="cancel">Hủy đơn hàng</el-button>
      </div>
    </div>

    <el-dialog v-model="payOpen" title="Chuyển khoản (giả lập)" width="420px">
      <el-alert type="warning" :closable="false" show-icon class="mb" title="Đây là bản thử nghiệm. Không chuyển tiền thật." />
      <el-descriptions :column="1" border>
        <el-descriptions-item label="Số tiền"><b class="price">{{ money(order.total) }}</b></el-descriptions-item>
        <el-descriptions-item label="Nội dung">SHOPVN {{ order.id }}</el-descriptions-item>
      </el-descriptions>
      <p class="muted">Dự án thật sẽ chuyển sang cổng thanh toán (VNPay, MoMo...) và nhận kết quả từ đó. Ở đây bấm nút bên dưới để giả lập đã chuyển xong.</p>
      <template #footer>
        <el-button @click="payOpen = false">Để sau</el-button>
        <el-button type="primary" :loading="busy" @click="pay">Tôi đã chuyển khoản</el-button>
      </template>
    </el-dialog>
  </template>
  <el-skeleton v-else :rows="8" animated class="mb" />
</template>

<style scoped>
.done { padding-bottom: 0; }
.title-row { display: flex; align-items: center; gap: 12px; }
.mb { margin-bottom: 20px; }
.ml { margin-left: 12px; }
.layout { display: grid; grid-template-columns: 1fr 360px; gap: 20px; align-items: start; }
.side { display: flex; flex-direction: column; gap: 20px; }
h3 { margin: 0 0 14px; }
.item { display: flex; gap: 12px; align-items: center; margin-bottom: 12px; }
.thumb { width: 60px; border-radius: 8px; overflow: hidden; flex-shrink: 0; }
.grow { flex: 1; }
.sum-row { display: flex; justify-content: space-between; margin-top: 10px; }
.total { font-size: 18px; font-weight: 700; }
@media (max-width: 860px) {
  .layout { grid-template-columns: 1fr; }
}
</style>
