package com.shop.review;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    @EntityGraph(attributePaths = "user")
    Page<Review> findByProduct_IdOrderByIdDesc(Long productId, Pageable pageable);

    Optional<Review> findByProduct_IdAndUser_Id(Long productId, Long userId);

    long countByProduct_Id(Long productId);

    @Query("select avg(r.rating) from Review r where r.product.id = :productId")
    Double averageRating(@Param("productId") Long productId);

    /**
     * Người này đã từng NHẬN được sản phẩm này chưa? Đi qua 3 bảng: order_items → orders → users.
     * "case when count > 0 then true else false end": đổi số đếm thành đúng/sai.
     */
    @Query("""
            select case when count(i) > 0 then true else false end
            from OrderItem i
            join i.order o
            where o.user.id = :userId
              and i.product.id = :productId
              and o.status = com.shop.order.OrderStatus.DELIVERED
            """)
    boolean hasReceived(@Param("userId") Long userId, @Param("productId") Long productId);
}
