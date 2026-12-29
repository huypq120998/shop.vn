-- Sản phẩm yêu thích. Mỗi người chỉ thích một sản phẩm một lần (UNIQUE).
-- Xóa người dùng hoặc sản phẩm thì các dòng yêu thích liên quan tự xóa theo (ON DELETE CASCADE).
CREATE TABLE wishlist_items (
                                id         BIGSERIAL PRIMARY KEY,
                                user_id    BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                                product_id BIGINT      NOT NULL REFERENCES products (id) ON DELETE CASCADE,
                                added_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
                                UNIQUE (user_id, product_id)
);