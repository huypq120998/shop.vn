import http from "./http";
import type {
  Cart, Category, CheckoutInput, Coupon, CouponCheck, CouponInput, Dashboard, Eligibility, OrderDetail,
  OrderStatus, OrderSummary, Page, ProductCard, ProductDetail, ProductInput, Review, User,
} from "./types";

/** Bỏ các tham số rỗng, để URL gọn: { q: "", page: 0 } thành ?page=0 */
function clean(params: Record<string, unknown>) {
  return Object.fromEntries(Object.entries(params).filter(([, v]) => v !== "" && v !== null && v !== undefined));
}

const get = <T>(url: string, params?: Record<string, unknown>) =>
  http.get<T>(url, { params: params && clean(params) }).then((r) => r.data);
const post = <T>(url: string, body?: unknown) => http.post<T>(url, body).then((r) => r.data);
const put = <T>(url: string, body?: unknown) => http.put<T>(url, body).then((r) => r.data);
const del = (url: string) => http.delete(url).then(() => undefined);

export interface ProductQuery {
  q?: string;
  categoryId?: number | null;
  minPrice?: number | null;
  maxPrice?: number | null;
  inStock?: boolean;
  sort?: string;
  page?: number;
  size?: number;
}

export const authApi = {
  me: () => get<User>("/auth/me"),
  login: (email: string, password: string) => post<User>("/auth/login", { email, password }),
  register: (name: string, email: string, password: string) => post<User>("/auth/register", { name, email, password }),
  logout: () => post<void>("/auth/logout"),
};

export const shopApi = {
  categories: () => get<Category[]>("/categories"),
  products: (query: ProductQuery) => get<Page<ProductCard>>("/products", { ...query }),
  product: (id: number) => get<ProductDetail>(`/products/${id}`),
  related: (id: number) => get<ProductCard[]>(`/products/${id}/related`),
  reviews: (id: number, page: number) => get<Page<Review>>(`/products/${id}/reviews`, { page }),
  eligibility: (id: number) => get<Eligibility>(`/me/reviews/${id}`),
  saveReview: (id: number, rating: number, comment: string) => put<Review>(`/me/reviews/${id}`, { rating, comment }),
};

export const cartApi = {
  get: () => get<Cart>("/cart"),
  add: (productId: number, quantity: number) => post<Cart>("/cart/items", { productId, quantity }),
  update: (productId: number, quantity: number) => put<Cart>(`/cart/items/${productId}`, { quantity }),
  remove: (productId: number) => http.delete<Cart>(`/cart/items/${productId}`).then((r) => r.data),
  checkCoupon: (code: string) => post<CouponCheck>("/coupons/check", { code }),
};

export const wishlistApi = {
  list: () => get<ProductCard[]>("/wishlist"),
  ids: () => get<number[]>("/wishlist/ids"),
  add: (productId: number) => put<void>(`/wishlist/${productId}`),
  remove: (productId: number) => del(`/wishlist/${productId}`),
};

export const orderApi = {
  place: (input: CheckoutInput) => post<OrderDetail>("/orders", input),
  mine: (page: number) => get<Page<OrderSummary>>("/orders", { page }),
  get: (id: number) => get<OrderDetail>(`/orders/${id}`),
  cancel: (id: number, reason: string) => post<OrderDetail>(`/orders/${id}/cancel`, { reason }),
  pay: (id: number) => post<OrderDetail>(`/orders/${id}/pay`),
};

export const adminApi = {
  dashboard: () => get<Dashboard>("/admin/dashboard"),

  products: (params: { q?: string; categoryId?: number | null; active?: boolean | null; page: number; size: number }) =>
    get<Page<ProductDetail>>("/admin/products", params),
  createProduct: (input: ProductInput) => post<ProductDetail>("/admin/products", input),
  updateProduct: (id: number, input: ProductInput) => put<ProductDetail>(`/admin/products/${id}`, input),
  deleteProduct: (id: number) => del(`/admin/products/${id}`),
  uploadImage: (id: number, file: File) => {
    const form = new FormData();
    form.append("file", file); // tên "file" khớp với @RequestParam("file") bên Java
    return http.post<ProductDetail>(`/admin/products/${id}/image`, form).then((r) => r.data);
  },

  createCategory: (name: string) => post<Category>("/admin/categories", { name }),
  renameCategory: (id: number, name: string) => put<Category>(`/admin/categories/${id}`, { name }),
  deleteCategory: (id: number) => del(`/admin/categories/${id}`),

  orders: (params: { status?: OrderStatus | null; q?: string; page: number; size: number }) =>
    get<Page<OrderSummary>>("/admin/orders", params),
  order: (id: number) => get<OrderDetail>(`/admin/orders/${id}`),
  changeStatus: (id: number, status: OrderStatus, note: string) =>
    put<OrderDetail>(`/admin/orders/${id}/status`, { status, note }),

  coupons: () => get<Coupon[]>("/admin/coupons"),
  createCoupon: (input: CouponInput) => post<Coupon>("/admin/coupons", input),
  updateCoupon: (id: number, input: CouponInput) => put<Coupon>(`/admin/coupons/${id}`, input),
  deleteCoupon: (id: number) => del(`/admin/coupons/${id}`),
};
