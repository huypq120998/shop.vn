# Deploy ShopVN lên Render (miễn phí)

Kết quả: một link `https://shopvn-xxxx.onrender.com` chạy cả trang web lẫn API.
Cách hoạt động: Dockerfile build Vue → nhét vào Spring Boot → chạy một app duy nhất. File `render.yaml` bảo Render tạo sẵn database + web service.

## 1. Đưa code lên GitHub (GitHub Desktop)

1. *File → Add local repository* → chọn thư mục `shopvn` → bấm *create a repository* nếu nó hỏi.
2. Bấm *Commit to main* → *Publish repository* (để Private cũng được).
3. Vào repo trên github.com → tab **Actions**: đợi tích xanh. Tích xanh nghĩa là backend build + test qua, frontend build qua, Docker build qua.
   Nếu ra X đỏ: bấm vào xem dòng lỗi, gửi cho Claude.

## 2. Tạo app trên Render

1. Đăng nhập https://render.com bằng GitHub.
2. *New* → **Blueprint** → chọn repo `shopvn`.
3. Render đọc `render.yaml` và hỏi **ADMIN_PASSWORD**: đặt mật khẩu admin của riêng mình (đừng để `admin12345` khi đã lên mạng).
4. Bấm *Apply*. Lần build đầu mất khoảng 5–10 phút.
5. Xong thì vào service `shopvn` → bấm link ở trên cùng. Đăng nhập admin bằng `admin@shopvn.vn` + mật khẩu vừa đặt.

Từ giờ mỗi lần push lên GitHub, Render tự deploy lại.

## Giới hạn của gói miễn phí

- Không ai vào trong **15 phút** thì app "ngủ". Lần mở tiếp theo phải đợi khoảng **1 phút** để nó dậy.
- Database miễn phí **hết hạn sau 30 ngày**. Sau đó có 14 ngày để nâng cấp, không thì Render xóa luôn dữ liệu. Muốn dùng tiếp miễn phí: xóa database cũ, *Apply* lại Blueprint để tạo cái mới (app tự đổ lại dữ liệu mẫu).
- Ảnh sản phẩm lưu trong database nên không bị mất khi app khởi động lại.

## Biến môi trường (đã cài sẵn trong render.yaml)

| Biến | Ý nghĩa |
|---|---|
| `DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USER`, `DB_PASSWORD` | Render tự lấy từ database `shopvn-db` |
| `JWT_SECRET` | Khóa ký token đăng nhập, Render tự tạo ngẫu nhiên |
| `COOKIE_SECURE=true` | Cookie chỉ gửi qua https |
| `ADMIN_PASSWORD` | Mật khẩu admin, chỉ dùng khi tạo admin lần đầu |
| `SAMPLE_DATA` | Mặc định `true`. Đặt `false` nếu không muốn dữ liệu mẫu |

## Chạy thử bản deploy ở máy (nếu Docker chạy được)

```powershell
docker compose --profile full up --build
```

Mở http://localhost:8080.
