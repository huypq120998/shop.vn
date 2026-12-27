<script setup lang="ts">
import { ElMessage, ElMessageBox } from "element-plus";
import { ref, watch } from "vue";
import { adminApi } from "@/api";
import type { OrderDetail, OrderStatus } from "@/api/types";
import OrderStatusTag from "@/components/OrderStatusTag.vue";
import { dateTime, money, PAYMENT, showError, STATUS } from "@/utils/format";

const props = defineProps<{ orderId: number | null }>();
const open = defineModel<boolean>({ required: true });
const emit = defineEmits<{ changed: [] }>();

const order = ref<OrderDetail | null>(null);
const busy = ref(false);

watch(
  () => [open.value, props.orderId] as const,
  async ([isOpen, id]) => {
    if (!isOpen || id === null) return;
    order.value = null;
    order.value = await adminApi.order(id).catch((e) => (showError(e), null));
  },
);

/** Backend gửi sẵn danh sách trạng thái được phép chuyển (nextStatuses): chỉ hiện đúng những nút đó. */
async function moveTo(status: OrderStatus) {
  if (!order.value) return;
  const cancelling = status === "CANCELLED";
  const answer = await ElMessageBox.prompt(
    cancelling ? "Lý do hủy (khách sẽ thấy)" : "Ghi chú (không bắt buộc)",
    `Chuyển sang "${STATUS[status].label}"`,
    { confirmButtonText: "Xác nhận", cancelButtonText: "Hủy", confirmButtonClass: cancelling ? "el-button--danger" : "" },
  ).catch(() => null);
  if (!answer) return;
  busy.value = true;
  try {
    order.value = await adminApi.changeStatus(order.value.id, status, answer.value ?? "");
    ElMessage.success(`Đơn #${order.value.id}: ${STATUS[status].label}`);
    emit("changed");
  } catch (e) {
    showError(e);
  } finally {
    busy.value = false;
  }
}
</script>

<template>
  <el-drawer v-model="open" :title="order ? `Đơn #${order.id}` : 'Đơn hàng'" size="520px">
    <div v-if="order" class="wrap">
      <div class="row">
        <OrderStatusTag :status="order.status" />
        <el-tag :type="order.paid ? 'success' : 'info'">{{ order.paid ? "Đã thanh toán" : "Chưa thanh toán" }}</el-tag>
        <span class="muted">{{ dateTime(order.createdAt) }}</span>
      </div>

      <div v-if="order.nextStatuses.length" class="actions">
        <el-button
          v-for="s in order.nextStatuses"
          :key="s"
          :type="s === 'CANCELLED' ? 'danger' : 'primary'"
          :plain="s === 'CANCELLED'"
          :loading="busy"
          @click="moveTo(s)"
        >
          {{ s === "CANCELLED" ? "Hủy đơn" : `Chuyển sang: ${STATUS[s].label}` }}
        </el-button>
      </div>

      <el-descriptions :column="1" border size="small">
        <el-descriptions-item label="Người nhận">{{ order.recipientName }}</el-descriptions-item>
        <el-descriptions-item label="Điện thoại">{{ order.phone }}</el-descriptions-item>
        <el-descriptions-item label="Địa chỉ">{{ order.address }}</el-descriptions-item>
        <el-descriptions-item v-if="order.note" label="Ghi chú">{{ order.note }}</el-descriptions-item>
        <el-descriptions-item label="Thanh toán">{{ PAYMENT[order.paymentMethod] }}</el-descriptions-item>
      </el-descriptions>

      <el-table :data="order.items" size="small" class="items">
        <el-table-column prop="productName" label="Sản phẩm" />
        <el-table-column prop="quantity" label="SL" width="50" align="right" />
        <el-table-column label="Thành tiền" width="110" align="right">
          <template #default="{ row }">{{ money(row.lineTotal) }}</template>
        </el-table-column>
      </el-table>
      <div class="sum"><span>Tạm tính</span><span>{{ money(order.subtotal) }}</span></div>
      <div v-if="order.discount" class="sum"><span>Giảm ({{ order.couponCode }})</span><span>−{{ money(order.discount) }}</span></div>
      <div class="sum"><span>Giao hàng</span><span>{{ money(order.shippingFee) }}</span></div>
      <div class="sum total"><span>Tổng</span><span class="price">{{ money(order.total) }}</span></div>

      <h4>Lịch sử</h4>
      <el-timeline>
        <el-timeline-item v-for="(e, i) in [...order.events].reverse()" :key="i" :timestamp="dateTime(e.createdAt)">
          {{ e.statusLabel }}<span v-if="e.note" class="muted"> · {{ e.note }}</span>
        </el-timeline-item>
      </el-timeline>
    </div>
    <el-skeleton v-else :rows="8" animated />
  </el-drawer>
</template>

<style scoped>
.wrap { display: flex; flex-direction: column; gap: 16px; }
.row { display: flex; align-items: center; gap: 10px; }
.actions { display: flex; flex-wrap: wrap; gap: 8px; }
.actions .el-button { margin-left: 0; }
.items { margin-top: 4px; }
.sum { display: flex; justify-content: space-between; }
.total { font-weight: 700; font-size: 16px; }
h4 { margin: 8px 0 0; }
</style>
