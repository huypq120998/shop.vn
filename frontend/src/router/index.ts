import { createRouter, createWebHistory } from "vue-router";
import { useAuthStore } from "@/stores/auth";

// Khai báo thêm trường cho meta, để TypeScript biết
declare module "vue-router" {
  interface RouteMeta {
    requiresAuth?: boolean;
    requiresAdmin?: boolean;
    title?: string;
  }
}

/** () => import(...): chỉ tải code của trang khi người dùng vào trang đó (lazy loading). */
const router = createRouter({
  history: createWebHistory(),
  scrollBehavior: () => ({ top: 0 }),
  routes: [
    {
      path: "/",
      component: () => import("@/layouts/ShopLayout.vue"),
      children: [
        { path: "", name: "home", component: () => import("@/views/shop/HomeView.vue") },
        { path: "products", name: "products", component: () => import("@/views/shop/ProductListView.vue"), meta: { title: "Sản phẩm" } },
        { path: "products/:id", name: "product", component: () => import("@/views/shop/ProductDetailView.vue") },
        { path: "cart", name: "cart", component: () => import("@/views/shop/CartView.vue"), meta: { requiresAuth: true, title: "Giỏ hàng" } },
        { path: "checkout", name: "checkout", component: () => import("@/views/shop/CheckoutView.vue"), meta: { requiresAuth: true, title: "Thanh toán" } },
        { path: "orders", name: "orders", component: () => import("@/views/shop/OrdersView.vue"), meta: { requiresAuth: true, title: "Đơn hàng của tôi" } },
        { path: "orders/:id", name: "order", component: () => import("@/views/shop/OrderDetailView.vue"), meta: { requiresAuth: true } },
        { path: "login", name: "login", component: () => import("@/views/auth/LoginView.vue"), meta: { title: "Đăng nhập" } },
        { path: "register", name: "register", component: () => import("@/views/auth/RegisterView.vue"), meta: { title: "Đăng ký" } },
      ],
    },
    {
      path: "/admin",
      component: () => import("@/layouts/AdminLayout.vue"),
      meta: { requiresAuth: true, requiresAdmin: true },
      children: [
        { path: "", name: "admin", component: () => import("@/views/admin/DashboardView.vue"), meta: { title: "Tổng quan" } },
        { path: "products", name: "admin-products", component: () => import("@/views/admin/ProductsView.vue"), meta: { title: "Sản phẩm" } },
        { path: "categories", name: "admin-categories", component: () => import("@/views/admin/CategoriesView.vue"), meta: { title: "Danh mục" } },
        { path: "orders", name: "admin-orders", component: () => import("@/views/admin/OrdersView.vue"), meta: { title: "Đơn hàng" } },
        { path: "coupons", name: "admin-coupons", component: () => import("@/views/admin/CouponsView.vue"), meta: { title: "Mã giảm giá" } },
      ],
    },
    { path: "/:pathMatch(.*)*", redirect: "/" },
  ],
});

/** Chạy trước MỖI lần chuyển trang: kiểm tra đăng nhập và quyền. */
router.beforeEach(async (to) => {
  const auth = useAuthStore();
  await auth.ensureLoaded();
  if (to.meta.requiresAuth && !auth.user) return { name: "login", query: { redirect: to.fullPath } };
  if (to.meta.requiresAdmin && !auth.isAdmin) return { name: "home" };
});

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · ShopVN` : "ShopVN - Thời trang mỗi ngày";
});

export default router;
