<script setup lang="ts">
import { Search } from "@element-plus/icons-vue";
import { ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { adminApi } from "@/api";
import type { OrderStatus, OrderSummary, Page } from "@/api/types";
import OrderStatusTag from "@/components/OrderStatusTag.vue";
import { dateTime, money, PAYMENT, showError, STATUS } from "@/utils/format";
import OrderDrawer from "./OrderDrawer.vue";

const route = useRoute();
const router = useRouter();
const tab = ref<OrderStatus | "ALL">((route.query.status as OrderStatus) ?? "ALL");
const q = ref("");
const page = ref(1);
const result = ref<Page<OrderSummary> | null>(null);
const loading = ref(false);
const drawerOpen = ref(false);
const selectedId = ref<number | null>(null);

const tabs: (OrderStatus | "ALL")[] = ["ALL", "PENDING", "CONFIRMED", "SHIPPING", "DELIVERED", "CANCELLED"];

async function load() {
  loading.value = true;
  try {
    result.value = await adminApi.orders({
      status: tab.value === "ALL" ? null : tab.value,
      q: q.value.trim(),
      page: page.value - 1,
      size: 10,
    });
  } catch (e) {
    showError(e);
  } finally {
    loading.value = false;
  }
}

watch(tab, () => {
  page.value = 1;
  router.replace({ query: tab.value === "ALL" ? {} : { status: tab.value } });
  load();
}, { immediate: true });

function open(row: OrderSummary) {
  selectedId.value = row.id;
  drawerOpen.value = true;
}
</script>

<template>
  <div class="card">
    <div class="toolbar">
      <el-tabs v-model="tab" class="tabs">
        <el-tab-pane v-for="t in tabs" :key="t" :name="t" :label="t === 'ALL' ? 'Tất cả' : STATUS[t].label" />
      </el-tabs>
      <el-input v-model="q" placeholder="Tên hoặc số điện thoại người nhận" :prefix-icon="Search" clearable class="w-search" @keyup.enter="(page = 1), load()" @clear="load" />
    </div>

    <el-table v-loading="loading" :data="result?.items" row-key="id" class="clickable" @row-click="open">
      <el-table-column label="Mã" width="80">
        <template #default="{ row }"><b>#{{ row.id }}</b></template>
      </el-table-column>
      <el-table-column label="Ngày đặt" width="150">
        <template #default="{ row }">{{ dateTime(row.createdAt) }}</template>
      </el-table-column>
      <el-table-column label="Khách hàng" min-width="200">
        <template #default="{ row }">
          <div>{{ row.recipientName }}</div>
          <div class="muted small">{{ row.customerEmail }}</div>
        </template>
      </el-table-column>
      <el-table-column label="Sản phẩm" min-width="200">
        <template #default="{ row }">
          {{ row.firstItemName }}<span v-if="row.itemCount > 1" class="muted"> +{{ row.itemCount - 1 }}</span>
        </template>
      </el-table-column>
      <el-table-column label="Tổng" width="120" align="right">
        <template #default="{ row }"><span class="price">{{ money(row.total) }}</span></template>
      </el-table-column>
      <el-table-column label="Thanh toán" width="150">
        <template #default="{ row }">
          <div class="small">{{ PAYMENT[row.paymentMethod as keyof typeof PAYMENT] }}</div>
          <el-tag :type="row.paid ? 'success' : 'info'" size="small">{{ row.paid ? "Đã trả" : "Chưa trả" }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="Trạng thái" width="130">
        <template #default="{ row }"><OrderStatusTag :status="row.status" /></template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="result && result.totalPages > 1"
      v-model:current-page="page"
      class="pager"
      layout="total, prev, pager, next"
      :total="result.totalItems"
      :page-size="10"
      @current-change="load"
    />
  </div>

  <OrderDrawer v-model="drawerOpen" :order-id="selectedId" @changed="load" />
</template>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; gap: 16px; flex-wrap: wrap; }
.tabs { flex: 1; min-width: 0; }
.w-search { width: 300px; }
.clickable :deep(tr) { cursor: pointer; }
.small { font-size: 12px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
