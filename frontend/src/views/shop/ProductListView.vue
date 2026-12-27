<script setup lang="ts">
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { shopApi } from "@/api";
import type { Category, Page, ProductCard } from "@/api/types";
import ProductCardItem from "@/components/ProductCardItem.vue";
import { showError } from "@/utils/format";

const route = useRoute();
const router = useRouter();
const PAGE_SIZE = 12;

const categories = ref<Category[]>([]);
const result = ref<Page<ProductCard> | null>(null);
const loading = ref(false);

/**
 * Bộ lọc nằm trên URL (?categoryId=1&sort=price_asc&page=2), không chỉ trong biến.
 * Nhờ vậy F5 không mất bộ lọc, gửi link cho người khác cũng mở đúng kết quả, nút Back cũng chạy đúng.
 */
const query = computed(() => {
  const q = route.query;
  const num = (v: unknown) => (typeof v === "string" && v !== "" && !isNaN(Number(v)) ? Number(v) : null);
  return {
    q: typeof q.q === "string" ? q.q : "",
    categoryId: num(q.categoryId),
    minPrice: num(q.minPrice),
    maxPrice: num(q.maxPrice),
    inStock: q.inStock === "true",
    sort: typeof q.sort === "string" ? q.sort : "newest",
    page: num(q.page) ?? 1,
  };
});

const priceRanges = [
  { label: "Tất cả mức giá", min: null, max: null },
  { label: "Dưới 200.000đ", min: null, max: 199_999 },
  { label: "200.000đ – 500.000đ", min: 200_000, max: 500_000 },
  { label: "Trên 500.000đ", min: 500_001, max: null },
];

const sorts = [
  { value: "newest", label: "Mới nhất" },
  { value: "best_selling", label: "Bán chạy" },
  { value: "price_asc", label: "Giá thấp đến cao" },
  { value: "price_desc", label: "Giá cao đến thấp" },
  { value: "rating", label: "Đánh giá cao" },
];

/** Đổi bộ lọc = đổi URL. Hàm watch bên dưới thấy URL đổi thì tự gọi API. */
function setFilter(patch: Record<string, string | number | boolean | null>, resetPage = true) {
  const next: Record<string, string> = {};
  for (const [k, v] of Object.entries({ ...route.query, ...patch, ...(resetPage ? { page: null } : {}) })) {
    if (v !== null && v !== "" && v !== false && v !== undefined) next[k] = String(v);
  }
  router.push({ name: "products", query: next });
}

const activeRange = computed(() =>
  priceRanges.findIndex((r) => r.min === query.value.minPrice && r.max === query.value.maxPrice),
);
const categoryName = computed(() => categories.value.find((c) => c.id === query.value.categoryId)?.name);

shopApi.categories().then((c) => (categories.value = c)).catch(showError);

watch(
  query,
  async (q) => {
    loading.value = true;
    try {
      result.value = await shopApi.products({ ...q, page: q.page - 1, size: PAGE_SIZE });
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
  <el-breadcrumb separator="/" class="crumb">
    <el-breadcrumb-item :to="{ name: 'home' }">Trang chủ</el-breadcrumb-item>
    <el-breadcrumb-item>{{ categoryName ?? "Tất cả sản phẩm" }}</el-breadcrumb-item>
  </el-breadcrumb>

  <div class="layout">
    <aside class="card filters">
      <h3>Danh mục</h3>
      <ul class="cat-list">
        <li :class="{ active: query.categoryId === null }" @click="setFilter({ categoryId: null })">Tất cả</li>
        <li v-for="c in categories" :key="c.id" :class="{ active: query.categoryId === c.id }" @click="setFilter({ categoryId: c.id })">
          {{ c.name }} <span class="muted">({{ c.productCount }})</span>
        </li>
      </ul>
      <h3>Khoảng giá</h3>
      <el-radio-group :model-value="activeRange" class="ranges" @change="(i) => setFilter({ minPrice: priceRanges[Number(i)].min, maxPrice: priceRanges[Number(i)].max })">
        <el-radio v-for="(r, i) in priceRanges" :key="r.label" :value="i">{{ r.label }}</el-radio>
      </el-radio-group>
      <h3>Tình trạng</h3>
      <el-checkbox :model-value="query.inStock" @change="(v) => setFilter({ inStock: Boolean(v) })">Chỉ hiện hàng còn</el-checkbox>
    </aside>

    <section>
      <div class="toolbar">
        <div>
          <span v-if="query.q">Kết quả cho "<b>{{ query.q }}</b>": </span>
          <span class="muted">{{ result?.totalItems ?? 0 }} sản phẩm</span>
        </div>
        <el-select :model-value="query.sort" style="width: 200px" aria-label="Sắp xếp" @change="(v: string) => setFilter({ sort: v })">
          <el-option v-for="s in sorts" :key="s.value" :value="s.value" :label="s.label" />
        </el-select>
      </div>

      <div v-loading="loading" class="grid-products">
        <ProductCardItem v-for="p in result?.items" :key="p.id" :product="p" />
      </div>
      <el-empty v-if="!loading && result?.items.length === 0" description="Không tìm thấy sản phẩm nào">
        <el-button @click="router.push({ name: 'products' })">Xóa bộ lọc</el-button>
      </el-empty>

      <el-pagination
        v-if="result && result.totalPages > 1"
        class="pager"
        background
        layout="prev, pager, next"
        :total="result.totalItems"
        :page-size="PAGE_SIZE"
        :current-page="query.page"
        @current-change="(p: number) => setFilter({ page: p }, false)"
      />
    </section>
  </div>
</template>

<style scoped>
.crumb { margin: 24px 0 16px; }
.layout { display: grid; grid-template-columns: 240px 1fr; gap: 20px; align-items: start; }
.filters h3 { font-size: 15px; margin: 0 0 10px; }
.filters h3:not(:first-child) { margin-top: 22px; }
.cat-list { list-style: none; padding: 0; margin: 0; }
.cat-list li { padding: 6px 10px; border-radius: 6px; cursor: pointer; }
.cat-list li:hover { background: #f4f2ef; }
.cat-list li.active { background: var(--el-color-primary-light-9); color: var(--el-color-primary); font-weight: 600; }
.ranges { display: flex; flex-direction: column; align-items: flex-start; }
.toolbar { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; gap: 12px; flex-wrap: wrap; }
.grid-products { min-height: 200px; }
.pager { margin-top: 24px; justify-content: center; }
@media (max-width: 800px) {
  .layout { grid-template-columns: 1fr; }
}
</style>
