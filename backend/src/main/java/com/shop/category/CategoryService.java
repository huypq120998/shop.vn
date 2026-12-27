package com.shop.category;

import com.shop.common.ApiException;
import com.shop.common.Text;
import com.shop.product.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class CategoryService {
    private final CategoryRepository categories;
    private final ProductRepository products;

    public CategoryService(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list() {
        return categories.findAllWithCounts();
    }

    public Category require(Long id) {
        return categories.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy danh mục"));
    }

    public Category create(String name) {
        String clean = Text.clean(name);
        if (categories.existsByNameIgnoreCase(clean)) {
            throw ApiException.conflict("Danh mục \"" + clean + "\" đã có");
        }
        return categories.save(new Category(clean));
    }

    public Category rename(Long id, String name) {
        Category category = require(id);
        category.rename(Text.clean(name));
        return category;
    }

    public void delete(Long id) {
        Category category = require(id);
        long count = products.countByCategory_Id(id);
        if (count > 0) {
            throw ApiException.conflict("Danh mục còn " + count + " sản phẩm, hãy chuyển chúng sang danh mục khác trước");
        }
        categories.delete(category);
    }
}
