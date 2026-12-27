<script setup lang="ts">
import { ref, watch } from "vue";
import { orderApi } from "@/api";
import type { OrderSummary, Page } from "@/api/types";
import OrderStatusTag from "@/components/OrderStatusTag.vue";
import { dateTime, money, showError } from "@/utils/format";

const page = ref(1);
const result = ref<Page<OrderSummary> | null>(null);
const loading = ref(false);

watch(
  page,
  async (p) => {
    loading.value = true;
    try {
      result.value = await orderApi.mine(p - 1);
    } catch (e) {
      showError(e);
    } finally {
      loading.value = false;
    }
  },
  { immediate: true },
);
</script>

<template>
  <h1 class="page-title">Đơn hàng của tôi</h1>
  <el-empty v-if="result && result.totalItems === 0" description="Bạn chưa có đơn hàng nào">
    <router-link :to="{ name: 'products' }"><el-button type="primary">Mua sắm ngay</el-button></router-link>
  </el-empty>
  <div v-loading="loading" class="list">
    <router-link v-for="o in result?.items" :key="o.id" :to="{ name: 'order', params: { id: o.id } }" class="card order">
      <div class="head">
        <b>Đơn #{{ o.id }}</b>
        <span class="muted">{{ dateTime(o.createdAt) }}</span>
        <OrderStatusTag :status="o.status" class="tag" />
      </div>
      <div class="body">
        <span>{{ o.firstItemName }}<span v-if="o.itemCount > 1" class="muted"> và {{ o.itemCount - 1 }} sản phẩm khác</span></span>
        <span class="price">{{ money(o.total) }}</span>
      </div>
    </router-link>
  </div>
  <el-pagination
    v-if="result && result.totalPages > 1"
    v-model:current-page="page"
    class="pager"
    background
    layout="prev, pager, next"
    :total="result.totalItems"
    :page-size="result.size"
  />
</template>

<style scoped>
.list { display: flex; flex-direction: column; gap: 12px; min-height: 100px; }
.order { display: block; transition: border-color .15s; }
.order:hover { border-color: var(--el-color-primary-light-5); }
.head { display: flex; align-items: center; gap: 12px; }
.tag { margin-left: auto; }
.body { display: flex; justify-content: space-between; margin-top: 10px; }
.pager { margin-top: 20px; justify-content: center; }
</style>
