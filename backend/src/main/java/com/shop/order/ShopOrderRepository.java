package com.shop.order;

import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ShopOrderRepository extends JpaRepository<ShopOrder, Long> {

    /** Chữ "WithItems" ở giữa chỉ để đọc cho dễ hiểu, Spring bỏ qua. @EntityGraph mới là thứ lấy kèm items. */
    @EntityGraph(attributePaths = {"items", "items.product"})
    Optional<ShopOrder> findWithItemsById(Long id);

    Page<ShopOrder> findByUser_IdOrderByIdDesc(Long userId, Pageable pageable);

    /** Trang quản trị: lọc theo trạng thái, tìm theo tên người nhận hoặc số điện thoại. */
    @EntityGraph(attributePaths = "user")
    @Query("""
            select o from ShopOrder o
            where (:status is null or o.status = :status)
              and (:q = '' or lower(o.recipientName) like :pattern escape '!' or o.phone like :pattern escape '!')
            """)
    Page<ShopOrder> search(@Param("status") OrderStatus status, @Param("q") String q,
                           @Param("pattern") String pattern, Pageable pageable);
}
