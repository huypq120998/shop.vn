// Phải khớp với các record ...Response bên Java.

export type Role = "CUSTOMER" | "ADMIN";

export interface User {
  id: number;
  email: string;
  name: string;
  phone: string | null;
  address: string | null;
  role: Role;
}

export interface Category {
  id: number;
  name: string;
  productCount: number | null;
}

export interface ProductCard {
  id: number;
  name: string;
  price: number;
  stock: number;
  soldCount: number;
  ratingAvg: number;
  ratingCount: number;
  categoryId: number;
  categoryName: string;
  imageUrl: string | null;
}

export interface ProductDetail extends ProductCard {
  description: string;
  active: boolean;
  version: number;
  createdAt: string;
}

export interface Page<T> {
  items: T[];
  page: number;
  size: number;
  totalItems: number;
  totalPages: number;
}

export interface CartLine {
  productId: number;
  name: string;
  price: number;
  stock: number;
  available: boolean;
  imageUrl: string | null;
  quantity: number;
  lineTotal: number;
}

export interface Cart {
  items: CartLine[];
  totalQuantity: number;
  subtotal: number;
}

export type OrderStatus = "PENDING" | "CONFIRMED" | "SHIPPING" | "DELIVERED" | "CANCELLED";
export type PaymentMethod = "COD" | "BANK_TRANSFER";

export interface OrderSummary {
  id: number;
  status: OrderStatus;
  statusLabel: string;
  paymentMethod: PaymentMethod;
  paid: boolean;
  total: number;
  itemCount: number;
  firstItemName: string;
  recipientName: string;
  customerEmail: string | null;
  createdAt: string;
}

export interface OrderItem {
  productId: number | null;
  productName: string;
  unitPrice: number;
  quantity: number;
  lineTotal: number;
  imageUrl: string | null;
}

export interface OrderEvent {
  status: OrderStatus;
  statusLabel: string;
  note: string;
  createdAt: string;
}

export interface OrderDetail {
  id: number;
  status: OrderStatus;
  statusLabel: string;
  paymentMethod: PaymentMethod;
  paid: boolean;
  recipientName: string;
  phone: string;
  address: string;
  note: string;
  subtotal: number;
  discount: number;
  shippingFee: number;
  total: number;
  couponCode: string | null;
  createdAt: string;
  items: OrderItem[];
  events: OrderEvent[];
  nextStatuses: OrderStatus[];
  canCancel: boolean;
}

export interface CheckoutInput {
  recipientName: string;
  phone: string;
  address: string;
  note: string;
  paymentMethod: PaymentMethod;
  couponCode: string | null;
}

export interface Review {
  id: number;
  rating: number;
  comment: string;
  userName: string;
  createdAt: string;
}

export interface Eligibility {
  canReview: boolean;
  myReview: Review | null;
}

export interface CouponCheck {
  code: string;
  subtotal: number;
  discount: number;
}

export type CouponType = "PERCENT" | "FIXED";

export interface Coupon {
  id: number;
  code: string;
  type: CouponType;
  value: number;
  minOrder: number;
  maxDiscount: number | null;
  expiresAt: string | null;
  usageLimit: number | null;
  usedCount: number;
  active: boolean;
}

export type CouponInput = Omit<Coupon, "id" | "usedCount">;

export interface ProductInput {
  categoryId: number | null;
  name: string;
  description: string;
  price: number;
  stock: number;
  active: boolean;
  version: number | null;
}

export interface Dashboard {
  summary: {
    revenueToday: number;
    revenueMonth: number;
    ordersToday: number;
    pendingOrders: number;
    customers: number;
    lowStockProducts: number;
  };
  dailyRevenue: { day: string; revenue: number; orders: number }[];
  ordersByStatus: { status: OrderStatus; count: number }[];
  topProducts: { productId: number | null; name: string; sold: number; revenue: number }[];
  lowStock: { id: number; name: string; stock: number }[];
}
