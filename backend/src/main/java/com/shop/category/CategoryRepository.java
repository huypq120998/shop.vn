package com.shop.category;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByNameIgnoreCase(String name);

    /** left join: danh mục chưa có sản phẩm vẫn hiện, với số 0. */
    @Query("""
            select new com.shop.category.CategoryResponse(c.id, c.name, count(p.id))
            from Category c
            left join Product p on p.category = c and p.active = true
            group by c.id, c.name
            order by c.name
            """)
    List<CategoryResponse> findAllWithCounts();
}
