package com.shop.product;

import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** JpaSpecificationExecutor: thêm khả năng tìm theo Specification (xem ProductSpecs). */
public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /** Ghi đè hàm có sẵn để lấy kèm danh mục trong cùng câu SQL (tránh N+1). */
    @Override
    @EntityGraph(attributePaths = "category")
    Page<Product> findAll(Specification<Product> spec, Pageable pageable);

    /** Đặt tên hàm dài: 4 sản phẩm cùng danh mục, đang bán, khác sản phẩm đang xem, bán chạy nhất. */
    @EntityGraph(attributePaths = "category")
    List<Product> findTop4ByCategory_IdAndActiveTrueAndIdNotOrderBySoldCountDesc(Long categoryId, Long excludeId);

    long countByCategory_Id(Long categoryId);

    @Query("select p.stock from Product p where p.id = :id")
    Integer findStock(@Param("id") Long id);

    /**
     * CHỐNG BÁN QUÁ SỐ HÀNG TRONG KHO.
     * Kiểm tra (stock >= :qty) và trừ kho nằm trong CÙNG MỘT câu UPDATE.
     * 2 người cùng mua món cuối cùng: PostgreSQL khóa dòng này khi người thứ nhất UPDATE,
     * người thứ hai phải đợi, rồi kiểm tra lại điều kiện với số kho MỚI (= 0) và không trừ được.
     * Trả về số dòng đã sửa: 1 là mua được, 0 là hết hàng.
     *
     * Nếu viết kiểu "đọc stock lên Java, so sánh, rồi lưu" thì 2 người có thể cùng đọc thấy còn 1,
     * cùng mua thành công, và kho thành -1. Đó là lỗi race condition.
     *
     * version + 1: báo cho khóa lạc quan biết sản phẩm vừa đổi (xem @Version trong Product).
     */
    @Modifying
    @Query("""
            update Product p
            set p.stock = p.stock - :qty, p.soldCount = p.soldCount + :qty, p.version = p.version + 1
            where p.id = :id and p.active = true and p.stock >= :qty
            """)
    int decreaseStock(@Param("id") Long id, @Param("qty") int qty);

    /** Trả hàng về kho khi hủy đơn. */
    @Modifying
    @Query("""
            update Product p
            set p.stock = p.stock + :qty, p.soldCount = p.soldCount - :qty, p.version = p.version + 1
            where p.id = :id
            """)
    int increaseStock(@Param("id") Long id, @Param("qty") int qty);
}
