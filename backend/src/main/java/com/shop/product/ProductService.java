package com.shop.product;

import static com.shop.product.ProductSpecs.*;

import com.shop.category.Category;
import com.shop.category.CategoryService;
import com.shop.common.ApiException;
import com.shop.common.PageResponse;
import com.shop.common.Text;
import java.io.IOException;
import java.util.List;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
@Transactional
public class ProductService {
    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/webp", "image/gif");

    /** Dữ liệu tạo hoặc sửa sản phẩm, đã được Controller kiểm tra. */
    public record ProductInput(Long categoryId, String name, String description, long price, int stock,
                               boolean active, Long version) {}

    private final ProductRepository products;
    private final CategoryService categories;
    private final ProductImageStorage images;

    public ProductService(ProductRepository products, CategoryService categories, ProductImageStorage images) {
        this.products = products;
        this.categories = categories;
        this.images = images;
    }

    /** Trang cửa hàng: chỉ sản phẩm đang bán. */
    @Transactional(readOnly = true)
    public PageResponse<ProductCard> search(String q, Long categoryId, Long minPrice, Long maxPrice,
                                            boolean inStock, String sort, int page, int size) {
        Specification<Product> spec = Specification.where(activeOnly())
                .and(nameContains(q))
                .and(inCategory(categoryId))
                .and(priceAtLeast(minPrice))
                .and(priceAtMost(maxPrice))
                .and(inStockOnly(inStock));
        return PageResponse.of(products.findAll(spec, pageRequest(page, size, sort)).map(ProductCard::from));
    }

    /** Trang quản trị: thấy cả sản phẩm đang ẩn. */
    @Transactional(readOnly = true)
    public PageResponse<ProductDetail> adminSearch(String q, Long categoryId, Boolean active, int page, int size) {
        Specification<Product> spec = Specification.where(nameContains(q))
                .and(inCategory(categoryId))
                .and(activeIs(active));
        return PageResponse.of(products.findAll(spec, pageRequest(page, size, "newest")).map(ProductDetail::from));
    }

    @Transactional(readOnly = true)
    public ProductDetail getActive(Long id) {
        Product p = require(id);
        if (!p.isActive()) {
            throw ApiException.notFound("Sản phẩm không còn bán");
        }
        return ProductDetail.from(p);
    }

    @Transactional(readOnly = true)
    public ProductDetail getForAdmin(Long id) {
        return ProductDetail.from(require(id));
    }

    @Transactional(readOnly = true)
    public List<ProductCard> related(Long id) {
        Product p = require(id);
        return products.findTop4ByCategory_IdAndActiveTrueAndIdNotOrderBySoldCountDesc(p.getCategory().getId(), id)
                .stream().map(ProductCard::from).toList();
    }

    public ProductDetail create(ProductInput in) {
        Category category = categories.require(in.categoryId());
        Product p = new Product(category, Text.clean(in.name()), Text.clean(in.description()), in.price(), in.stock());
        if (!in.active()) {
            p.update(category, p.getName(), p.getDescription(), in.price(), in.stock(), false);
        }
        return ProductDetail.from(products.save(p));
    }

    /**
     * Khóa lạc quan qua nhiều request: trang quản trị gửi kèm version lúc mở form.
     * Trong lúc admin đang sửa mà có khách mua hàng (kho đổi, version tăng), version sẽ không khớp:
     * báo lỗi thay vì ghi đè số kho cũ lên số kho mới.
     */
    public ProductDetail update(Long id, ProductInput in) {
        Product p = require(id);
        if (in.version() == null || in.version() != p.getVersion()) {
            throw ApiException.conflict("Sản phẩm vừa thay đổi (có thể do khách vừa mua). Tải lại rồi sửa tiếp");
        }
        p.update(categories.require(in.categoryId()), Text.clean(in.name()), Text.clean(in.description()),
                in.price(), in.stock(), in.active());
        products.flush(); // chạy UPDATE ngay để version mới có trong kết quả trả về
        return ProductDetail.from(p);
    }

    public void delete(Long id) {
        products.delete(require(id)); // ảnh, giỏ hàng, đánh giá tự xóa theo (CASCADE); đơn cũ vẫn giữ tên và giá
    }

    public ProductDetail uploadImage(Long id, MultipartFile file) {
        Product p = require(id);
        if (file.isEmpty()) {
            throw ApiException.badRequest("File rỗng");
        }
        if (!IMAGE_TYPES.contains(file.getContentType())) {
            throw ApiException.badRequest("Chỉ nhận ảnh PNG, JPEG, WEBP hoặc GIF");
        }
        try {
            images.save(id, file.getContentType(), file.getBytes());
        } catch (IOException e) {
            throw ApiException.badRequest("Không đọc được file");
        }
        p.imageChanged();
        products.flush();
        return ProductDetail.from(p);
    }

    @Transactional(readOnly = true)
    public ProductImageStorage.Image image(Long id) {
        return images.load(id).orElseThrow(() -> ApiException.notFound("Sản phẩm chưa có ảnh"));
    }

    public Product require(Long id) {
        return products.findById(id).orElseThrow(() -> ApiException.notFound("Không tìm thấy sản phẩm"));
    }

    private static PageRequest pageRequest(int page, int size, String sort) {
        Sort order = switch (sort == null ? "" : sort) {
            case "price_asc" -> Sort.by("price").and(Sort.by("id"));
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price").and(Sort.by("id"));
            case "best_selling" -> Sort.by(Sort.Direction.DESC, "soldCount").and(Sort.by("id"));
            case "rating" -> Sort.by(Sort.Direction.DESC, "ratingAvg", "ratingCount").and(Sort.by("id"));
            default -> Sort.by(Sort.Direction.DESC, "createdAt", "id"); // "newest"
        };
        return PageRequest.of(Math.max(page, 0), Math.clamp(size, 1, 60), order);
    }
}
