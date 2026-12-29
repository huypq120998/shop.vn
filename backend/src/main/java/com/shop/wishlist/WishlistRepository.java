package com.shop.wishlist;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface WishlistRepository extends JpaRepository<WishlistItem, Long> {

    /** Danh sách yêu thích kèm sản phẩm và danh mục, MỘT câu SQL (tránh N+1). Bỏ qua sản phẩm đã ẩn. */
    @Query("""
            select w from WishlistItem w
            join fetch w.product p
            join fetch p.category
            where w.user.id = :userId and p.active = true
            order by w.id desc
            """)
    List<WishlistItem> findByUserWithProduct(@Param("userId") Long userId);

    /** Chỉ lấy id sản phẩm, để frontend biết trái tim nào cần tô đỏ. */
    @Query("select w.product.id from WishlistItem w where w.user.id = :userId")
    List<Long> findProductIds(@Param("userId") Long userId);

    boolean existsByUser_IdAndProduct_Id(Long userId, Long productId);

    @Modifying
    @Query("delete from WishlistItem w where w.user.id = :userId and w.product.id = :productId")
    int deleteOne(@Param("userId") Long userId, @Param("productId") Long productId);
}