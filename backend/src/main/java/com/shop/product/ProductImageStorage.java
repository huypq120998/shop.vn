package com.shop.product;

import java.util.Optional;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Cất ảnh sản phẩm trong PostgreSQL (cột BYTEA), viết SQL tay bằng JdbcTemplate.
 * Chọn database vì gói miễn phí của nơi deploy xóa ổ đĩa mỗi lần khởi động lại.
 * Dự án thật thường cất ảnh ở dịch vụ riêng như Amazon S3, Cloudinary.
 */
@Repository
public class ProductImageStorage {

    public record Image(String contentType, byte[] data) {}

    private final JdbcTemplate jdbc;

    public ProductImageStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** "ON CONFLICT ... DO UPDATE": chưa có thì thêm, có rồi thì thay. Gọi là "upsert". */
    public void save(Long productId, String contentType, byte[] data) {
        jdbc.update("""
                INSERT INTO product_images (product_id, content_type, data) VALUES (?, ?, ?)
                ON CONFLICT (product_id) DO UPDATE SET content_type = EXCLUDED.content_type, data = EXCLUDED.data
                """, productId, contentType, data);
    }

    public Optional<Image> load(Long productId) {
        try {
            return Optional.of(jdbc.queryForObject(
                    "SELECT content_type, data FROM product_images WHERE product_id = ?",
                    (rs, rowNum) -> new Image(rs.getString("content_type"), rs.getBytes("data")),
                    productId));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }
}
