<script setup lang="ts">
import { ShoppingCart } from "@element-plus/icons-vue";
import { ElMessage } from "element-plus";
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import { shopApi } from "@/api";
import type { Eligibility, Page, ProductCard, ProductDetail, Review } from "@/api/types";
import ProductCardItem from "@/components/ProductCardItem.vue";
import ProductImage from "@/components/ProductImage.vue";
import { useAuthStore } from "@/stores/auth";
import { useCartStore } from "@/stores/cart";
import { dateOnly, money, showError } from "@/utils/format";
import WishlistButton from "@/components/WishlistButton.vue";

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();
const cart = useCartStore();

const product = ref<ProductDetail | null>(null);
const related = ref<ProductCard[]>([]);
const reviews = ref<Page<Review> | null>(null);
const eligibility = ref<Eligibility | null>(null);
const notFound = ref(false);
const quantity = ref(1);
const adding = ref(false);
const myRating = ref(5);
const myComment = ref("");
const savingReview = ref(false);

const id = computed(() => Number(route.params.id));
const maxQty = computed(() => Math.min(product.value?.stock ?? 1, 99));

// Đổi sang sản phẩm khác (bấm vào "sản phẩm liên quan") thì id đổi, phải tải lại
watch(
  id,
  async (productId) => {
    notFound.value = false;
    quantity.value = 1;
    try {
      product.value = await shopApi.product(productId);
    } catch {
      notFound.value = true;
      return;
    }
    shopApi.related(productId).then((r) => (related.value = r)).catch(() => {});
    loadReviews(0);
    if (auth.user) {
      eligibility.value = await shopApi.eligibility(productId).catch(() => null);
      if (eligibility.value?.myReview) {
        myRating.value = eligibility.value.myReview.rating;
        myComment.value = eligibility.value.myReview.comment;
      }
    }
  },
  { immediate: true },
);

async function loadReviews(page: number) {
  reviews.value = await shopApi.reviews(id.value, page).catch(() => null);
}

/** Chưa đăng nhập thì đưa sang trang đăng nhập, xong quay lại đúng trang này. */
async function addToCart(goToCheckout: boolean) {
  if (!auth.user) {
    router.push({ name: "login", query: { redirect: route.fullPath } });
    return;
  }
  adding.value = true;
  try {
    await cart.add(id.value, quantity.value);
    if (goToCheckout) router.push({ name: "checkout" });
    else ElMessage.success("Đã thêm vào giỏ hàng");
  } catch (e) {
    showError(e);
  } finally {
    adding.value = false;
  }
}

async function saveReview() {
  savingReview.value = true;
  try {
    await shopApi.saveReview(id.value, myRating.value, myComment.value);
    ElMessage.success("Cảm ơn bạn đã đánh giá");
    product.value = await shopApi.product(id.value); // điểm trung bình đã đổi
    loadReviews(0);
  } catch (e) {
    showError(e);
  } finally {
    savingReview.value = false;
  }
}
</script>

<template>
  <el-result v-if="notFound" icon="warning" title="Không tìm thấy sản phẩm" sub-title="Sản phẩm có thể đã ngừng bán">
    <template #extra>
      <el-button type="primary" @click="router.push({ name: 'products' })">Xem sản phẩm khác</el-button>
    </template>
  </el-result>

  <template v-else-if="product">
    <el-breadcrumb separator="/" class="crumb">
      <el-breadcrumb-item :to="{ name: 'home' }">Trang chủ</el-breadcrumb-item>
      <el-breadcrumb-item :to="{ name: 'products', query: { categoryId: product.categoryId } }">{{ product.categoryName }}</el-breadcrumb-item>
      <el-breadcrumb-item>{{ product.name }}</el-breadcrumb-item>
    </el-breadcrumb>

    <div class="card detail">
      <div class="image"><ProductImage :src="product.imageUrl" :alt="product.name" /></div>
      <div class="info">
        <h1>{{ product.name }}</h1>
        <div class="stats">
          <template v-if="product.ratingCount > 0">
            <el-rate :model-value="product.ratingAvg" disabled allow-half />
            <span>{{ product.ratingAvg.toFixed(1) }} ({{ product.ratingCount }} đánh giá)</span>
            <el-divider direction="vertical" />
          </template>
          <span>Đã bán {{ product.soldCount }}</span>
        </div>
        <div class="price big">{{ money(product.price) }}</div>

        <div class="row">
          <span class="label">Tình trạng</span>
          <el-tag v-if="product.stock === 0" type="info">Hết hàng</el-tag>
          <el-tag v-else-if="product.stock <= 5" type="warning">Chỉ còn {{ product.stock }} sản phẩm</el-tag>
          <el-tag v-else type="success">Còn hàng</el-tag>
        </div>
        <div v-if="product.stock > 0" class="row">
          <span class="label">Số lượng</span>
          <el-input-number v-model="quantity" :min="1" :max="maxQty" aria-label="Số lượng" />
        </div>

        <div class="actions">
          <el-button size="large" :icon="ShoppingCart" :disabled="product.stock === 0" :loading="adding" @click="addToCart(false)">
            Thêm vào giỏ
          </el-button>
          <el-button size="large" type="primary" :disabled="product.stock === 0" :loading="adding" @click="addToCart(true)">
            Mua ngay
          </el-button>
            <WishlistButton :product-id="product.id" :size="40" />
        </div>
        <el-alert type="info" :closable="false" class="ship">Miễn phí giao hàng cho đơn từ 500.000đ</el-alert>
      </div>
    </div>

    <div class="card block">
      <h2>Mô tả sản phẩm</h2>
      <p class="desc">{{ product.description || "Chưa có mô tả" }}</p>
    </div>

    <div class="card block">
      <h2>Đánh giá</h2>
      <div v-if="eligibility?.canReview" class="my-review">
        <div class="label">{{ eligibility.myReview ? "Sửa đánh giá của bạn" : "Bạn đã nhận hàng, hãy cho shop xin đánh giá nhé" }}</div>
        <el-rate v-model="myRating" />
        <el-input v-model="myComment" type="textarea" :rows="3" maxlength="2000" placeholder="Bạn thấy sản phẩm thế nào?" />
        <el-button type="primary" :loading="savingReview" @click="saveReview">Gửi đánh giá</el-button>
      </div>
      <p v-else-if="auth.user" class="muted">Mua và nhận hàng xong thì bạn đánh giá được sản phẩm này.</p>

      <el-empty v-if="reviews && reviews.totalItems === 0" description="Chưa có đánh giá nào" :image-size="80" />
      <div v-for="r in reviews?.items" :key="r.id" class="review">
        <div class="review-head">
          <b>{{ r.userName }}</b>
          <el-rate :model-value="r.rating" disabled size="small" />
          <span class="muted">{{ dateOnly(r.createdAt) }}</span>
        </div>
        <p>{{ r.comment }}</p>
      </div>
      <el-pagination
        v-if="reviews && reviews.totalPages > 1"
        layout="prev, pager, next"
        small
        :total="reviews.totalItems"
        :page-size="reviews.size"
        @current-change="(p: number) => loadReviews(p - 1)"
      />
    </div>

    <template v-if="related.length">
      <div class="section-head"><h2>Có thể bạn cũng thích</h2></div>
      <div class="grid-products">
        <ProductCardItem v-for="p in related" :key="p.id" :product="p" />
      </div>
    </template>
  </template>

  <el-skeleton v-else :rows="10" animated class="crumb" />
</template>

<style scoped>
.crumb { margin: 24px 0 16px; }
.detail { display: grid; grid-template-columns: 1fr 1fr; gap: 32px; }
.image { border-radius: 12px; overflow: hidden; }
h1 { margin: 0 0 8px; font-size: 26px; }
.stats { display: flex; align-items: center; gap: 8px; color: var(--shop-muted); font-size: 14px; }
.big { font-size: 30px; margin: 18px 0; padding: 14px 18px; background: #faf7f4; border-radius: 10px; }
.row { display: flex; align-items: center; gap: 16px; margin-bottom: 16px; }
.label { width: 90px; color: var(--shop-muted); }
.actions { display: flex; gap: 12px; margin: 24px 0 16px; }
.actions .el-button { flex: 1; }
.block { margin-top: 20px; }
.block h2 { font-size: 18px; margin: 0 0 12px; }
.desc { white-space: pre-line; line-height: 1.7; margin: 0; }
.my-review { display: flex; flex-direction: column; gap: 10px; align-items: flex-start; padding: 16px; background: #faf7f4; border-radius: 10px; margin-bottom: 16px; }
.my-review .el-textarea { width: 100%; }
.review { border-top: 1px solid #f0eeea; padding: 12px 0; }
.review-head { display: flex; align-items: center; gap: 10px; }
.review p { margin: 6px 0 0; }
@media (max-width: 800px) {
  .detail { grid-template-columns: 1fr; }
}
</style>
