import axios, { AxiosError } from "axios";

/** Lỗi từ backend, mang theo mã HTTP và câu thông báo ("detail" do GlobalExceptionHandler bên Java gửi). */
export class ApiError extends Error {
  constructor(
    public status: number,
    message: string,
  ) {
    super(message);
  }
}

/** Mọi lời gọi backend đi qua đây. Cookie đăng nhập (JWT) được trình duyệt tự gửi kèm. */
const http = axios.create({ baseURL: "/api" });

let onUnauthorized: (() => void) | null = null;
export function setUnauthorizedHandler(handler: () => void) {
  onUnauthorized = handler;
}

// Interceptor: chạy cho MỌI response lỗi, đổi về một kiểu lỗi duy nhất có câu tiếng Việt
http.interceptors.response.use(
  (response) => response,
  (error: AxiosError<{ detail?: string }>) => {
    const status = error.response?.status ?? 0;
    const fallback =
      status === 0 || status >= 500
        ? "Không kết nối được máy chủ"
        : status === 401
          ? "Bạn cần đăng nhập"
          : status === 403
            ? "Bạn không có quyền làm việc này"
            : `Lỗi ${status}`;
    if (status === 401 && !error.config?.url?.startsWith("/auth/")) onUnauthorized?.();
    return Promise.reject(new ApiError(status, error.response?.data?.detail ?? fallback));
  },
);

export default http;
