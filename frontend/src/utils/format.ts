import { ElMessage } from "element-plus";
import type { OrderStatus, PaymentMethod } from "@/api/types";

const number = new Intl.NumberFormat("vi-VN");

/** 150000 thành "150.000đ" */
export const money = (v: number) => `${number.format(v)}đ`;

export const dateTime = (iso: string) =>
  new Date(iso).toLocaleString("vi-VN", { dateStyle: "short", timeStyle: "short" });

export const dateOnly = (iso: string) => new Date(iso).toLocaleDateString("vi-VN");

type TagType = "primary" | "success" | "warning" | "info" | "danger";

export const STATUS: Record<OrderStatus, { label: string; type: TagType }> = {
  PENDING: { label: "Chờ xác nhận", type: "warning" },
  CONFIRMED: { label: "Đã xác nhận", type: "primary" },
  SHIPPING: { label: "Đang giao", type: "primary" },
  DELIVERED: { label: "Đã giao", type: "success" },
  CANCELLED: { label: "Đã hủy", type: "info" },
};

export const PAYMENT: Record<PaymentMethod, string> = {
  COD: "Thanh toán khi nhận hàng",
  BANK_TRANSFER: "Chuyển khoản",
};

/** Phải khớp với OrderService bên Java: đơn từ 500.000đ miễn phí giao hàng, dưới đó 30.000đ. */
export const FREE_SHIPPING_FROM = 500_000;
export const SHIPPING_FEE = 30_000;

/** Hiện lỗi ở góc trên màn hình. Dùng trong khối catch. */
export function showError(e: unknown) {
  ElMessage.error(e instanceof Error ? e.message : "Có lỗi xảy ra");
}
