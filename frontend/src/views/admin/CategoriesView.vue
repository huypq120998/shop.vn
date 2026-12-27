<script setup lang="ts">
import { Plus } from "@element-plus/icons-vue";
import { ElMessage, ElMessageBox } from "element-plus";
import { onMounted, ref } from "vue";
import { adminApi, shopApi } from "@/api";
import type { Category } from "@/api/types";
import { showError } from "@/utils/format";

const categories = ref<Category[]>([]);
const loading = ref(false);

async function load() {
  loading.value = true;
  categories.value = await shopApi.categories().catch((e) => (showError(e), []));
  loading.value = false;
}

/** Hộp nhập tên dùng chung cho thêm và sửa. Trả về null nếu bấm Hủy. */
async function askName(title: string, current = "") {
  const answer = await ElMessageBox.prompt("Tên danh mục", title, {
    inputValue: current,
    confirmButtonText: "Lưu",
    cancelButtonText: "Hủy",
    inputValidator: (v) => (v && v.trim().length > 0 && v.length <= 100) || "Tên từ 1 đến 100 ký tự",
  }).catch(() => null);
  return answer ? answer.value.trim() : null;
}

async function create() {
  const name = await askName("Thêm danh mục");
  if (!name) return;
  try {
    await adminApi.createCategory(name);
    ElMessage.success("Đã thêm danh mục");
    load();
  } catch (e) {
    showError(e);
  }
}

async function rename(c: Category) {
  const name = await askName("Đổi tên danh mục", c.name);
  if (!name || name === c.name) return;
  try {
    await adminApi.renameCategory(c.id, name);
    load();
  } catch (e) {
    showError(e);
  }
}

async function remove(c: Category) {
  const ok = await ElMessageBox.confirm(`Xóa danh mục "${c.name}"?`, "Xóa danh mục", {
    type: "warning", confirmButtonText: "Xóa", cancelButtonText: "Hủy", confirmButtonClass: "el-button--danger",
  }).catch(() => false);
  if (!ok) return;
  try {
    await adminApi.deleteCategory(c.id);
    ElMessage.success("Đã xóa danh mục");
    load();
  } catch (e) {
    showError(e); // ví dụ: "Danh mục còn 5 sản phẩm..."
  }
}

onMounted(load);
</script>

<template>
  <div class="card narrow">
    <div class="toolbar">
      <span class="muted">Danh mục còn sản phẩm thì không xóa được.</span>
      <el-button type="primary" :icon="Plus" @click="create">Thêm danh mục</el-button>
    </div>
    <el-table v-loading="loading" :data="categories">
      <el-table-column prop="name" label="Tên danh mục" />
      <el-table-column prop="productCount" label="Sản phẩm đang bán" width="170" align="right" />
      <el-table-column label="" width="140" align="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="rename(row as Category)">Đổi tên</el-button>
          <el-button link type="danger" @click="remove(row as Category)">Xóa</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<style scoped>
.narrow { max-width: 720px; }
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
</style>
