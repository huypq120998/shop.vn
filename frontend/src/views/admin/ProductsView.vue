<script setup lang="ts">
import { Plus, Search } from "@element-plus/icons-vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { onMounted, reactive, ref } from "vue";
import { adminApi, shopApi } from "@/api";
import type { Category, Page, ProductDetail } from "@/api/types";
import ProductImage from "@/components/ProductImage.vue";
import { money, showError } from "@/utils/format";
import ProductFormDialog from "./ProductFormDialog.vue";

const categories = ref<Category[]>([]);
const result = ref<Page<ProductDetail> | null>(null);
const loading = ref(false);
const filter = reactive({ q: "", categoryId: null as number | null, active: null as boolean | null, page: 1 });
const dialogOpen = ref(false);
const editing = ref<ProductDetail | null>(null);

async function load() {
  loading.value = true;
  try {
    result.value = await adminApi.products({ ...filter, page: filter.page - 1, size: 10 });
  } catch (e) {
    showError(e);
  } finally {
    loading.value = false;
  }
}

function search() {
  filter.page = 1;
  load();
}

function openForm(p: ProductDetail | null) {
  editing.value = p;
  dialogOpen.value = true;
}

async function remove(p: ProductDetail) {
  const ok = await ElMessageBox.confirm(
    `Xóa "${p.name}"? Đơn hàng cũ vẫn giữ tên và giá. Muốn tạm ngừng bán thì nên chọn "Ẩn" thay vì xóa.`,
    "Xóa sản phẩm",
    { type: "warning", confirmButtonText: "Xóa", cancelButtonText: "Hủy", confirmButtonClass: "el-button--danger" },
  ).catch(() => false);
  if (!ok) return;
  try {
    await adminApi.deleteProduct(p.id);
    ElMessage.success("Đã xóa sản phẩm");
    load();
  } catch (e) {
    showError(e);
  }
}

onMounted(async () => {
  categories.value = await shopApi.categories().catch(() => []);
  load();
});
</script>

<template>
  <div class="card">
    <div class="toolbar">
      <el-input v-model="filter.q" placeholder="Tìm theo tên" :prefix-icon="Search" clearable class="w-search" @keyup.enter="search" @clear="search" />
      <el-select v-model="filter.categoryId" placeholder="Mọi danh mục" clearable class="w-select" @change="search">
        <el-option v-for="c in categories" :key="c.id" :value="c.id" :label="c.name" />
      </el-select>
      <el-select v-model="filter.active" placeholder="Mọi trạng thái" clearable class="w-select" @change="search">
        <el-option :value="true" label="Đang bán" />
        <el-option :value="false" label="Đang ẩn" />
      </el-select>
      <el-button type="primary" :icon="Plus" class="ml-auto" @click="openForm(null)">Thêm sản phẩm</el-button>
    </div>

    <el-table v-loading="loading" :data="result?.items" row-key="id">
      <el-table-column label="Ảnh" width="72">
        <template #default="{ row }">
          <div class="thumb"><ProductImage :src="row.imageUrl" :alt="row.name" /></div>
        </template>
      </el-table-column>
      <el-table-column prop="name" label="Tên" min-width="200" />
      <el-table-column prop="categoryName" label="Danh mục" width="140" />
      <el-table-column label="Giá" width="120" align="right">
        <template #default="{ row }">{{ money(row.price) }}</template>
      </el-table-column>
      <el-table-column label="Kho" width="80" align="right">
        <template #default="{ row }">
          <span :class="{ low: row.stock <= 5 }">{{ row.stock }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="soldCount" label="Đã bán" width="80" align="right" />
      <el-table-column label="Trạng thái" width="110">
        <template #default="{ row }">
          <el-tag :type="row.active ? 'success' : 'info'" size="small">{{ row.active ? "Đang bán" : "Đang ẩn" }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="" width="140" align="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openForm(row as ProductDetail)">Sửa</el-button>
          <el-button link type="danger" @click="remove(row as ProductDetail)">Xóa</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      v-if="result && result.totalPages > 1"
      v-model:current-page="filter.page"
      class="pager"
      layout="total, prev, pager, next"
      :total="result.totalItems"
      :page-size="10"
      @current-change="load"
    />
  </div>

  <ProductFormDialog v-model="dialogOpen" :product="editing" :categories="categories" @saved="load" />
</template>

<style scoped>
.toolbar { display: flex; gap: 12px; margin-bottom: 16px; flex-wrap: wrap; }
.w-search { width: 260px; }
.w-select { width: 170px; }
.ml-auto { margin-left: auto; }
.thumb { width: 44px; border-radius: 6px; overflow: hidden; }
.low { color: var(--el-color-danger); font-weight: 700; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
