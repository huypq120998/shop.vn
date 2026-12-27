<script setup lang="ts">
import { Plus } from "@element-plus/icons-vue";
import type { FormInstance, FormRules } from "element-plus";
import { ElMessage, ElMessageBox } from "element-plus";
import { onMounted, reactive, ref } from "vue";
import { adminApi } from "@/api";
import type { Coupon, CouponInput } from "@/api/types";
import { dateTime, money, showError } from "@/utils/format";

const coupons = ref<Coupon[]>([]);
const loading = ref(false);
const dialogOpen = ref(false);
const editingId = ref<number | null>(null);
const saving = ref(false);
const formRef = ref<FormInstance>();
const empty = (): CouponInput => ({ code: "", type: "PERCENT", value: 10, minOrder: 0, maxDiscount: null, expiresAt: null, usageLimit: null, active: true });
const form = reactive<CouponInput>(empty());

const rules: FormRules = {
  code: [
    { required: true, message: "Chưa nhập mã", trigger: "blur" },
    { pattern: /^[A-Za-z0-9_-]{3,30}$/, message: "3–30 ký tự: chữ, số, - hoặc _", trigger: "blur" },
  ],
};

async function load() {
  loading.value = true;
  coupons.value = await adminApi.coupons().catch((e) => (showError(e), []));
  loading.value = false;
}

function openForm(c: Coupon | null) {
  editingId.value = c?.id ?? null;
  Object.assign(form, c ? { ...c } : empty());
  dialogOpen.value = true;
}

async function save() {
  if (!(await formRef.value?.validate().catch(() => false))) return;
  saving.value = true;
  try {
    const input = { ...form, maxDiscount: form.type === "PERCENT" ? form.maxDiscount : null };
    if (editingId.value) await adminApi.updateCoupon(editingId.value, input);
    else await adminApi.createCoupon(input);
    ElMessage.success("Đã lưu mã giảm giá");
    dialogOpen.value = false;
    load();
  } catch (e) {
    showError(e);
  } finally {
    saving.value = false;
  }
}

async function remove(c: Coupon) {
  const ok = await ElMessageBox.confirm(`Xóa mã ${c.code}?`, "Xóa mã giảm giá", {
    type: "warning", confirmButtonText: "Xóa", cancelButtonText: "Hủy", confirmButtonClass: "el-button--danger",
  }).catch(() => false);
  if (!ok) return;
  await adminApi.deleteCoupon(c.id).then(load).catch(showError);
}

const describe = (c: Coupon) =>
  c.type === "PERCENT"
    ? `Giảm ${c.value}%${c.maxDiscount ? `, tối đa ${money(c.maxDiscount)}` : ""}`
    : `Giảm ${money(c.value)}`;

const isExpired = (c: Coupon) => c.expiresAt !== null && new Date(c.expiresAt) < new Date();

onMounted(load);
</script>

<template>
  <div class="card">
    <div class="toolbar">
      <span class="muted">Khách nhập mã ở trang thanh toán.</span>
      <el-button type="primary" :icon="Plus" @click="openForm(null)">Thêm mã</el-button>
    </div>
    <el-table v-loading="loading" :data="coupons">
      <el-table-column label="Mã" width="140">
        <template #default="{ row }"><b>{{ row.code }}</b></template>
      </el-table-column>
      <el-table-column label="Ưu đãi" min-width="200">
        <template #default="{ row }">{{ describe(row as Coupon) }}</template>
      </el-table-column>
      <el-table-column label="Đơn tối thiểu" width="130" align="right">
        <template #default="{ row }">{{ row.minOrder ? money(row.minOrder) : "—" }}</template>
      </el-table-column>
      <el-table-column label="Đã dùng" width="110" align="right">
        <template #default="{ row }">{{ row.usedCount }}{{ row.usageLimit ? ` / ${row.usageLimit}` : "" }}</template>
      </el-table-column>
      <el-table-column label="Hết hạn" width="150">
        <template #default="{ row }">{{ row.expiresAt ? dateTime(row.expiresAt) : "Không" }}</template>
      </el-table-column>
      <el-table-column label="Trạng thái" width="110">
        <template #default="{ row }">
          <el-tag v-if="!row.active" type="info" size="small">Tắt</el-tag>
          <el-tag v-else-if="isExpired(row as Coupon)" type="warning" size="small">Hết hạn</el-tag>
          <el-tag v-else type="success" size="small">Đang chạy</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="" width="120" align="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openForm(row as Coupon)">Sửa</el-button>
          <el-button link type="danger" @click="remove(row as Coupon)">Xóa</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>

  <el-dialog v-model="dialogOpen" :title="editingId ? 'Sửa mã giảm giá' : 'Thêm mã giảm giá'" width="520px">
    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="Mã" prop="code">
        <el-input v-model="form.code" :disabled="editingId !== null" maxlength="30" placeholder="VD: SALE20" />
      </el-form-item>
      <div class="two">
        <el-form-item label="Loại">
          <el-select v-model="form.type">
            <el-option value="PERCENT" label="Giảm theo %" />
            <el-option value="FIXED" label="Giảm số tiền" />
          </el-select>
        </el-form-item>
        <el-form-item :label="form.type === 'PERCENT' ? 'Mức giảm (%)' : 'Mức giảm (đồng)'">
          <el-input-number v-model="form.value" :min="1" :max="form.type === 'PERCENT' ? 100 : 100_000_000" :controls="false" class="full" />
        </el-form-item>
        <el-form-item label="Đơn tối thiểu (đồng)">
          <el-input-number v-model="form.minOrder" :min="0" :step="10000" :controls="false" class="full" />
        </el-form-item>
        <el-form-item v-if="form.type === 'PERCENT'" label="Giảm tối đa (đồng)">
          <el-input-number v-model="form.maxDiscount" :min="1" :controls="false" placeholder="Không giới hạn" class="full" :value-on-clear="null" />
        </el-form-item>
        <el-form-item label="Số lượt dùng tối đa">
          <el-input-number v-model="form.usageLimit" :min="1" :controls="false" placeholder="Không giới hạn" class="full" :value-on-clear="null" />
        </el-form-item>
        <el-form-item label="Hết hạn lúc">
          <el-date-picker v-model="form.expiresAt" type="datetime" placeholder="Không hết hạn" value-format="YYYY-MM-DDTHH:mm:ssZ" class="full" />
        </el-form-item>
      </div>
      <el-form-item label="Bật mã">
        <el-switch v-model="form.active" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogOpen = false">Hủy</el-button>
      <el-button type="primary" :loading="saving" @click="save">Lưu</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.toolbar { display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px; }
.two { display: grid; grid-template-columns: 1fr 1fr; gap: 0 12px; }
.full { width: 100%; }
</style>
