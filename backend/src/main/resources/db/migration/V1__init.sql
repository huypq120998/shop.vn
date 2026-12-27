-- Toàn bộ cấu trúc database của ShopVN.
-- Muốn đổi về sau: tạo file mới V2__..., V3__..., KHÔNG sửa file này.

CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) NOT NULL UNIQUE,
    name          VARCHAR(100) NOT NULL,
    phone         VARCHAR(20),
    address       VARCHAR(500),
    password_hash VARCHAR(100) NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('CUSTOMER', 'ADMIN')),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE categories (
    id         BIGSERIAL PRIMARY KEY,
    name       VARCHAR(100) NOT NULL UNIQUE,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE TABLE products (
    id               BIGSERIAL PRIMARY KEY,
    -- Không có ON DELETE: database CẤM xóa danh mục khi còn sản phẩm
    category_id      BIGINT        NOT NULL REFERENCES categories (id),
    name             VARCHAR(200)  NOT NULL,
    description      VARCHAR(5000) NOT NULL DEFAULT '',
    price            BIGINT        NOT NULL CHECK (price >= 0),          -- đơn vị: đồng
    -- Lớp chặn cuối cùng: dù code có lỗi, kho cũng không bao giờ âm
    stock            INTEGER       NOT NULL CHECK (stock >= 0),
    sold_count       INTEGER       NOT NULL DEFAULT 0,
    rating_avg       DOUBLE PRECISION NOT NULL DEFAULT 0,
    rating_count     INTEGER       NOT NULL DEFAULT 0,
    active           BOOLEAN       NOT NULL DEFAULT TRUE,               -- false = đang ẩn
    image_updated_at TIMESTAMPTZ,                                      -- null = chưa có ảnh
    version          BIGINT        NOT NULL DEFAULT 0,                  -- khóa lạc quan, xem Product.java
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX idx_products_category ON products (category_id);
CREATE INDEX idx_products_active_created ON products (active, created_at DESC);

-- Ảnh sản phẩm tách bảng riêng: danh sách sản phẩm không phải kéo theo dữ liệu ảnh nặng
CREATE TABLE product_images (
    product_id   BIGINT PRIMARY KEY REFERENCES products (id) ON DELETE CASCADE,
    content_type VARCHAR(100) NOT NULL,
    data         BYTEA        NOT NULL
);

CREATE TABLE cart_items (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT  NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    product_id BIGINT  NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    quantity   INTEGER NOT NULL CHECK (quantity > 0),
    added_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (user_id, product_id)    -- một sản phẩm chỉ có một dòng trong giỏ, chỉ tăng số lượng
);

CREATE TABLE coupons (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(30) NOT NULL UNIQUE,
    type         VARCHAR(10) NOT NULL CHECK (type IN ('PERCENT', 'FIXED')),
    value        BIGINT      NOT NULL CHECK (value > 0),
    min_order    BIGINT      NOT NULL DEFAULT 0,
    max_discount BIGINT,                 -- giảm tối đa, chỉ dùng cho PERCENT. null = không giới hạn
    expires_at   TIMESTAMPTZ,            -- null = không hết hạn
    usage_limit  INTEGER,                -- null = không giới hạn lượt
    used_count   INTEGER     NOT NULL DEFAULT 0,
    active       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- "order" là từ khóa của SQL nên bảng tên "orders"
CREATE TABLE orders (
    id             BIGSERIAL PRIMARY KEY,
    user_id        BIGINT       NOT NULL REFERENCES users (id),
    status         VARCHAR(20)  NOT NULL
                   CHECK (status IN ('PENDING', 'CONFIRMED', 'SHIPPING', 'DELIVERED', 'CANCELLED')),
    payment_method VARCHAR(20)  NOT NULL CHECK (payment_method IN ('COD', 'BANK_TRANSFER')),
    paid           BOOLEAN      NOT NULL DEFAULT FALSE,
    recipient_name VARCHAR(100) NOT NULL,
    phone          VARCHAR(20)  NOT NULL,
    address        VARCHAR(500) NOT NULL,
    note           VARCHAR(500) NOT NULL DEFAULT '',
    subtotal       BIGINT       NOT NULL,
    discount       BIGINT       NOT NULL DEFAULT 0,
    shipping_fee   BIGINT       NOT NULL DEFAULT 0,
    total          BIGINT       NOT NULL,
    coupon_code    VARCHAR(30),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_orders_user ON orders (user_id, id DESC);
CREATE INDEX idx_orders_status_created ON orders (status, created_at);

-- Chép lại tên và giá LÚC MUA. Sau này sản phẩm đổi giá hay bị xóa, đơn cũ vẫn đúng.
CREATE TABLE order_items (
    id           BIGSERIAL PRIMARY KEY,
    order_id     BIGINT       NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    product_id   BIGINT       REFERENCES products (id) ON DELETE SET NULL,
    product_name VARCHAR(200) NOT NULL,
    unit_price   BIGINT       NOT NULL,
    quantity     INTEGER      NOT NULL CHECK (quantity > 0),
    line_total   BIGINT       NOT NULL
);
CREATE INDEX idx_order_items_order ON order_items (order_id);
CREATE INDEX idx_order_items_product ON order_items (product_id);

-- Lịch sử trạng thái của đơn, hiện thành dòng thời gian
CREATE TABLE order_events (
    id         BIGSERIAL PRIMARY KEY,
    order_id   BIGINT      NOT NULL REFERENCES orders (id) ON DELETE CASCADE,
    status     VARCHAR(20) NOT NULL,
    note       VARCHAR(500) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_order_events_order ON order_events (order_id);

CREATE TABLE reviews (
    id         BIGSERIAL PRIMARY KEY,
    product_id BIGINT       NOT NULL REFERENCES products (id) ON DELETE CASCADE,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    rating     INTEGER      NOT NULL CHECK (rating BETWEEN 1 AND 5),
    comment    VARCHAR(2000) NOT NULL DEFAULT '',
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    UNIQUE (product_id, user_id)    -- mỗi người đánh giá một sản phẩm một lần (sửa được)
);
