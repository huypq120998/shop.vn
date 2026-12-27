# ShopVN

Web bán hàng thời trang: khách xem hàng, bỏ giỏ, nhập mã giảm giá, đặt hàng, thanh toán (giả lập), đánh giá. Admin có trang tổng quan với biểu đồ, quản lý đơn, sản phẩm (kèm ảnh), danh mục và mã giảm giá.

| Phần | Dùng gì |
|---|---|
| Frontend | Vue 3, TypeScript, Vite, **Element Plus**, Pinia, Vue Router, ECharts |
| Backend | Java 21, Spring Boot 3.5, Spring Security (JWT trong cookie), JPA, Flyway |
| Database | PostgreSQL |

## Chạy ở máy (Windows)

Cần có: **JDK 21**, **Node 20+**, **PostgreSQL** (cái đang dùng cho TaskFlow là được).

**1. Tạo database** (chỉ làm 1 lần). Mở *SQL Shell (psql)* trong Start menu, đăng nhập user `postgres`, gõ:

```sql
CREATE ROLE shopvn LOGIN PASSWORD 'shopvn';
CREATE DATABASE shopvn OWNER shopvn;
```

**2. Backend.** IntelliJ → *Open* → chọn thư mục `backend` → đợi Maven tải xong → chạy `ShopApplication`.
Lần đầu chạy, app tự tạo bảng và đổ dữ liệu mẫu (18 sản phẩm, 40 đơn hàng, đánh giá...).
Xem API: http://localhost:8080/swagger-ui.html

**3. Frontend.** Mở PowerShell:

```powershell
cd frontend
npm install
npm run dev
```

Mở http://localhost:5173 (Vite tự chuyển các lời gọi `/api` sang backend ở cổng 8080).

## Tài khoản có sẵn

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Admin | admin@shopvn.vn | admin12345 |
| Khách | minhanh@shopvn.vn | khach12345 |
| Khách | quocbao@shopvn.vn | khach12345 |
| Khách | thuha@shopvn.vn | khach12345 |

Mã giảm giá để thử: `GIAM10` (giảm 10%, tối đa 50k, đơn từ 300k), `FREESHIP` (giảm 30k, đơn từ 200k), `CHAOBAN50K` (giảm 50k, đơn từ 500k), `HETHAN` (đã hết hạn, để xem báo lỗi).

## Đọc code từ đâu

**Frontend** (`frontend/src`), đọc theo thứ tự:

1. `main.ts`: cài Element Plus (tiếng Việt), Pinia, router.
2. `router/index.ts`: danh sách trang, chặn trang cần đăng nhập/quyền admin.
3. `api/http.ts` + `api/index.ts`: axios, mọi lời gọi backend nằm ở đây.
4. `stores/auth.ts`, `stores/cart.ts`: trạng thái dùng chung (người dùng, giỏ hàng).
5. `views/shop/`: trang của khách. Hay nhất là `ProductListView.vue` (bộ lọc lưu trên URL) và `CheckoutView.vue` (form + mã giảm giá).
6. `views/admin/`: trang admin. `DashboardView.vue` (biểu đồ), `OrdersView.vue` + `OrderDrawer.vue` (bảng + ngăn kéo chi tiết).

**Backend** (`backend/src/main/java/com/shop`): mỗi thư mục là một chức năng, bên trong luôn có `Controller` (nhận request) → `Service` (xử lý) → `Repository` (truy vấn DB).
Chỗ đáng xem nhất: `order/OrderService.java`, hàm `place()`, chỗ đặt hàng: trừ kho an toàn khi nhiều người mua cùng lúc, áp mã, tính phí ship.

```
backend/
  src/main/java/com/shop/
    auth/ cart/ category/ coupon/ order/ product/ review/ report/ user/
    config/    bảo mật, JWT, phục vụ trang Vue khi deploy
    seed/      dữ liệu mẫu
  src/main/resources/db/migration/V1__init.sql   tất cả bảng
frontend/
  src/ api/ stores/ router/ layouts/ components/ views/
```

## Deploy

Xem [DEPLOY.md](DEPLOY.md): đưa lên GitHub rồi Render tự build, có link chạy thật.
