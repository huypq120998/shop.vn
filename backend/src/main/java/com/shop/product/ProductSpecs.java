package com.shop.product;

import com.shop.common.Text;
import org.springframework.data.jpa.domain.Specification;

/**
 * SPECIFICATION: mỗi hàm là MỘT điều kiện lọc, viết bằng code Java thay vì chuỗi JPQL.
 * Ghép các điều kiện lại tùy ý bằng .and(...). Hàm trả về null nghĩa là "không lọc gì",
 * Spring tự bỏ qua. Rất hợp với trang lọc có nhiều ô tùy chọn như trang sản phẩm.
 */
public final class ProductSpecs {
    private ProductSpecs() {}

    public static Specification<Product> activeOnly() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    public static Specification<Product> activeIs(Boolean active) {
        return active == null ? null : (root, query, cb) -> cb.equal(root.get("active"), active);
    }

    public static Specification<Product> nameContains(String q) {
        if (Text.clean(q).isEmpty()) {
            return null;
        }
        String pattern = Text.likePattern(q);
        return (root, query, cb) -> cb.like(cb.lower(root.<String>get("name")), pattern, '!');
    }

    public static Specification<Product> inCategory(Long categoryId) {
        return categoryId == null ? null
                : (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    public static Specification<Product> priceAtLeast(Long min) {
        return min == null ? null : (root, query, cb) -> cb.greaterThanOrEqualTo(root.<Long>get("price"), min);
    }

    public static Specification<Product> priceAtMost(Long max) {
        return max == null ? null : (root, query, cb) -> cb.lessThanOrEqualTo(root.<Long>get("price"), max);
    }

    public static Specification<Product> inStockOnly(boolean only) {
        return !only ? null : (root, query, cb) -> cb.greaterThan(root.<Integer>get("stock"), 0);
    }
}
