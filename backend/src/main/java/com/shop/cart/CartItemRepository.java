package com.shop.cart;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {

    /** Lấy giỏ hàng kèm sản phẩm và danh mục, MỘT câu SQL. */
    @Query("""
            select c from CartItem c
            join fetch c.product p
            join fetch p.category
            where c.user.id = :userId
            order by c.id
            """)
    List<CartItem> findByUserWithProduct(@Param("userId") Long userId);

    Optional<CartItem> findByUser_IdAndProduct_Id(Long userId, Long productId);

    @Modifying
    @Query("delete from CartItem c where c.user.id = :userId")
    int deleteByUser(@Param("userId") Long userId);
}
