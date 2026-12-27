<script setup lang="ts">
import { BarChart, LineChart } from "echarts/charts";
import { GridComponent, TooltipComponent } from "echarts/components";
import { use } from "echarts/core";
import { CanvasRenderer } from "echarts/renderers";
import { computed, onMounted, ref } from "vue";
import VChart from "vue-echarts";
import { adminApi } from "@/api";
import type { Dashboard } from "@/api/types";
import { money, showError, STATUS } from "@/utils/format";

// ECharts chia nhỏ: chỉ nạp những loại biểu đồ dùng tới, file tải về nhẹ hơn
use([CanvasRenderer, LineChart, BarChart, GridComponent, TooltipComponent]);

const data = ref<Dashboard | null>(null);
const BLUE = "#257de0";
const GRID = "#ebe9e5";
const INK = "#6b7280";

onMounted(async () => {
  try {
    data.value = await adminApi.dashboard();
  } catch (e) {
    showError(e);
  }
});

const cards = computed(() => {
  const s = data.value?.summary;
  if (!s) return [];
  return [
    { label: "Doanh thu hôm nay", value: money(s.revenueToday) },
    { label: "Doanh thu tháng này", value: money(s.revenueMonth) },
    { label: "Đơn hôm nay", value: String(s.ordersToday) },
    { label: "Đơn chờ xác nhận", value: String(s.pendingOrders), to: { name: "admin-orders", query: { status: "PENDING" } } },
    { label: "Khách hàng", value: String(s.customers) },
    { label: "Sắp hết hàng", value: String(s.lowStockProducts), warn: s.lowStockProducts > 0 },
  ];
});

const shortVnd = (v: number) => (v >= 1_000_000 ? `${(v / 1_000_000).toFixed(1)}tr` : v >= 1000 ? `${v / 1000}k` : String(v));

const revenueOption = computed(() => {
  const rows = data.value?.dailyRevenue ?? [];
  return {
    grid: { left: 52, right: 16, top: 16, bottom: 28 },
    tooltip: {
      trigger: "axis",
      axisPointer: { type: "line", lineStyle: { color: "#9ca3af" } },
      formatter: (items: { dataIndex: number }[]) => {
        const r = rows[items[0].dataIndex];
        return `${new Date(r.day).toLocaleDateString("vi-VN")}<br/><b>${money(r.revenue)}</b> · ${r.orders} đơn`;
      },
    },
    xAxis: {
      type: "category",
      data: rows.map((r) => r.day.slice(8, 10) + "/" + r.day.slice(5, 7)),
      axisLine: { lineStyle: { color: GRID } },
      axisLabel: { color: INK },
      axisTick: { show: false },
    },
    yAxis: {
      type: "value",
      splitLine: { lineStyle: { color: GRID } },
      axisLabel: { color: INK, formatter: shortVnd },
    },
    series: [
      {
        type: "line",
        data: rows.map((r) => r.revenue),
        color: BLUE,
        lineStyle: { width: 2 },
        symbol: "circle",
        symbolSize: 6,
        areaStyle: { color: "rgba(37,125,224,0.08)" },
      },
    ],
  };
});

const statusOption = computed(() => {
  const order = ["PENDING", "CONFIRMED", "SHIPPING", "DELIVERED", "CANCELLED"] as const;
  const counts = order.map((s) => data.value?.ordersByStatus.find((x) => x.status === s)?.count ?? 0);
  return {
    grid: { left: 96, right: 36, top: 8, bottom: 8 },
    tooltip: { trigger: "item", formatter: (p: { name: string; value: number }) => `${p.name}: <b>${p.value}</b> đơn` },
    xAxis: { type: "value", show: false },
    yAxis: {
      type: "category",
      inverse: true,
      data: order.map((s) => STATUS[s].label),
      axisLine: { show: false },
      axisTick: { show: false },
      axisLabel: { color: INK },
    },
    series: [
      {
        type: "bar",
        data: counts,
        color: BLUE,
        barWidth: 14,
        itemStyle: { borderRadius: [0, 4, 4, 0] },
        label: { show: true, position: "right", color: "#1f2328" },
      },
    ],
  };
});
</script>

<template>
  <div v-if="data">
    <div class="cards">
      <component :is="c.to ? 'router-link' : 'div'" v-for="c in cards" :key="c.label" :to="c.to" class="card stat" :class="{ warn: c.warn }">
        <div class="muted">{{ c.label }}</div>
        <div class="value">{{ c.value }}</div>
      </component>
    </div>

    <div class="charts">
      <div class="card">
        <h3>Doanh thu 30 ngày gần nhất</h3>
        <p class="muted small">Không tính đơn đã hủy</p>
        <v-chart :option="revenueOption" autoresize class="chart" />
      </div>
      <div class="card">
        <h3>Đơn hàng theo trạng thái</h3>
        <p class="muted small">Tất cả đơn từ trước đến nay</p>
        <v-chart :option="statusOption" autoresize class="chart" />
      </div>
    </div>

    <div class="charts">
      <div class="card">
        <h3>Bán chạy 30 ngày qua</h3>
        <el-table :data="data.topProducts" size="small">
          <el-table-column type="index" label="#" width="40" />
          <el-table-column prop="name" label="Sản phẩm" />
          <el-table-column prop="sold" label="Đã bán" width="80" align="right" />
          <el-table-column label="Doanh thu" width="120" align="right">
            <template #default="{ row }">{{ money(row.revenue) }}</template>
          </el-table-column>
        </el-table>
      </div>
      <div class="card">
        <h3>Sắp hết hàng</h3>
        <el-table :data="data.lowStock" size="small" empty-text="Không có sản phẩm nào sắp hết">
          <el-table-column prop="name" label="Sản phẩm" />
          <el-table-column label="Còn lại" width="90" align="right">
            <template #default="{ row }">
              <el-tag :type="row.stock === 0 ? 'danger' : 'warning'" size="small">{{ row.stock }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </div>
  </div>
  <el-skeleton v-else :rows="10" animated />
</template>

<style scoped>
.cards { display: grid; grid-template-columns: repeat(6, 1fr); gap: 12px; margin-bottom: 16px; }
.stat { padding: 16px; display: block; }
a.stat:hover { border-color: var(--el-color-primary-light-5); }
.stat .value { font-size: 22px; font-weight: 700; margin-top: 6px; }
.stat.warn .value { color: var(--el-color-warning); }
.charts { display: grid; grid-template-columns: 1.4fr 1fr; gap: 16px; margin-bottom: 16px; }
h3 { margin: 0; font-size: 16px; }
.small { font-size: 13px; margin: 4px 0 8px; }
.chart { height: 260px; }
@media (max-width: 1100px) {
  .cards { grid-template-columns: repeat(3, 1fr); }
  .charts { grid-template-columns: 1fr; }
}
</style>
