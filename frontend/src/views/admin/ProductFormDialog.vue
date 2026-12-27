<script setup lang="ts">
import type { FormInstance, FormRules, UploadRequestOptions } from "element-plus";
import { ElMessage } from "element-plus";
import { reactive, ref, watch } from "vue";
import { adminApi } from "@/api";
import type { Category, ProductDetail, ProductInput } from "@/api/types";
import ProductImage from "@/components/ProductImage.vue";
import { showError } from "@/utils/format";

const props = defineProps<{ product: ProductDetail | null; categories: Category[] }>();
const open = defineModel<boolean>({ required: true });
const emit = defineEmits<{ saved: [] }>();

const formRef = ref<FormInstance>();
const saving = ref(false);
const uploading = ref(false);
/** Sản phẩm đang sửa. Tạo mới xong thì gán vào đây, để upload ảnh được ngay. */
const editing = ref<ProductDetail | null>(null);
const form = reactive<ProductInput>({ categoryId: null, name: "", description: "", price: 0, stock: 0, active: true, version: null });

const rules: FormRules = {
  name: [{ required: true, message: "Chưa nhập tên sản phẩm", trigger: "blur" }],
  categoryId: [{ required: true, message: "Chưa chọn danh mục", trigger: "change" }],
};

// Mỗi lần mở hộp thoại: điền dữ liệu của sản phẩm đang sửa, hoặc để trống nếu tạo mới
watch(open, (isOpen) => {
  if (!isOpen) return;
  editing.value = props.product;
  fill(props.product);
  formRef.value?.clearValidate();
});

function fill(p: ProductDetail | null) {
  Object.assign(form, p
    ? { categoryId: p.categoryId, name: p.name, description: p.description, price: p.price, stock: p.stock, active: p.active, version: p.version }
    : { categoryId: props.categories[0]?.id ?? null, name: "", description: "", price: 0, stock: 0, active: true, version: null });
}

async function save() {
  if (!(await formRef.value?.validate().catch(() => false))) return;
  saving.value = true;
  try {
    if (editing.value) {
      editing.value = await adminApi.updateProduct(editing.value.id, { ...form });
      ElMessage.success("Đã lưu sản phẩm");
      open.value = false;
    } else {
      editing.value = await adminApi.createProduct({ ...form });
      ElMessage.success("Đã tạo sản phẩm. Giờ bạn có thể thêm ảnh");
    }
    fill(editing.value); // lấy version mới, lần lưu sau mới không bị báo xung đột
    emit("saved");
  } catch (e) {
    showError(e);
  } finally {
    saving.value = false;
  }
}

function beforeUpload(file: File) {
  if (file.size > 3 * 1024 * 1024) {
    ElMessage.error("Ảnh tối đa 3 MB");
    return false;
  }
  return true;
}

/** Element Plus gọi hàm này thay vì tự gửi file, để dùng chung axios (có xử lý lỗi, cookie đăng nhập). */
async function upload(options: UploadRequestOptions) {
  if (!editing.value) return;
  uploading.value = true;
  try {
    editing.value = await adminApi.uploadImage(editing.value.id, options.file);
    form.version = editing.value.version;
    ElMessage.success("Đã cập nhật ảnh");
    emit("saved");
  } catch (e) {
    showError(e);
  } finally {
    uploading.value = false;
  }
}
</script>

<template>
  <el-dialog v-model="open" :title="editing ? 'Sửa sản phẩm' : 'Thêm sản phẩm'" width="720px">
    <div class="layout">
      <div class="image-col">
        <div class="preview"><ProductImage :src="editing?.imageUrl ?? null" :alt="form.name" /></div>
        <el-upload
          v-if="editing"
          :show-file-list="false"
          accept="image/png,image/jpeg,image/webp,image/gif"
          :before-upload="beforeUpload"
          :http-request="upload"
        >
          <el-button :loading="uploading" class="full">{{ editing.imageUrl ? "Đổi ảnh" : "Tải ảnh lên" }}</el-button>
        </el-upload>
        <p v-else class="muted small">Lưu sản phẩm trước, rồi thêm ảnh.</p>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="form-col">
        <el-form-item label="Tên sản phẩm" prop="name">
          <el-input v-model="form.name" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="Danh mục" prop="categoryId">
          <el-select v-model="form.categoryId" placeholder="Chọn danh mục">
            <el-option v-for="c in categories" :key="c.id" :value="c.id" :label="c.name" />
          </el-select>
        </el-form-item>
        <div class="two">
          <el-form-item label="Giá (đồng)">
            <el-input-number v-model="form.price" :min="0" :step="1000" :controls="false" class="full" />
          </el-form-item>
          <el-form-item label="Số lượng trong kho">
            <el-input-number v-model="form.stock" :min="0" class="full" />
          </el-form-item>
        </div>
        <el-form-item label="Mô tả">
          <el-input v-model="form.description" type="textarea" :rows="4" maxlength="5000" />
        </el-form-item>
        <el-form-item label="Đang bán">
          <el-switch v-model="form.active" active-text="Hiện trên cửa hàng" inactive-text="Ẩn" />
        </el-form-item>
      </el-form>
    </div>
    <template #footer>
      <el-button @click="open = false">Đóng</el-button>
      <el-button type="primary" :loading="saving" @click="save">{{ editing ? "Lưu" : "Tạo sản phẩm" }}</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.layout { display: grid; grid-template-columns: 200px 1fr; gap: 24px; }
.preview { border-radius: 10px; overflow: hidden; margin-bottom: 10px; border: 1px solid #ebe9e5; }
.image-col :deep(.el-upload) { width: 100%; }
.full { width: 100%; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 12px; }
.small { font-size: 13px; }
</style>
