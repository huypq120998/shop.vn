package com.shop.coupon;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CouponRepository extends JpaRepository<Coupon, Long> {

    Optional<Coupon> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<Coupon> findAllByOrderByIdDesc();

    /** Giống decreaseStock: kiểm tra còn lượt và tăng số lượt đã dùng trong CÙNG một câu UPDATE. */
    @Modifying
    @Query("""
            update Coupon c set c.usedCount = c.usedCount + 1
            where c.id = :id and (c.usageLimit is null or c.usedCount < c.usageLimit)
            """)
    int tryUse(@Param("id") Long id);

    /** Trả lại lượt dùng khi hủy đơn. */
    @Modifying
    @Query("update Coupon c set c.usedCount = c.usedCount - 1 where upper(c.code) = upper(:code) and c.usedCount > 0")
    int release(@Param("code") String code);
}
