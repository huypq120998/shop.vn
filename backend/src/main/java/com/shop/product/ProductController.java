package com.shop.product;

import com.shop.common.PageResponse;
import java.time.Duration;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/** API công khai cho trang cửa hàng. */
@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;

    public ProductController(ProductService service) {
        this.service = service;
    }

    /** Ví dụ: /api/products?q=áo&categoryId=1&minPrice=100000&sort=price_asc&page=0&size=12 */
    @GetMapping
    public PageResponse<ProductCard> search(@RequestParam(defaultValue = "") String q,
                                            @RequestParam(required = false) Long categoryId,
                                            @RequestParam(required = false) Long minPrice,
                                            @RequestParam(required = false) Long maxPrice,
                                            @RequestParam(defaultValue = "false") boolean inStock,
                                            @RequestParam(defaultValue = "newest") String sort,
                                            @RequestParam(defaultValue = "0") int page,
                                            @RequestParam(defaultValue = "12") int size) {
        return service.search(q, categoryId, minPrice, maxPrice, inStock, sort, page, size);
    }

    @GetMapping("/{id}")
    public ProductDetail get(@PathVariable Long id) {
        return service.getActive(id);
    }

    @GetMapping("/{id}/related")
    public List<ProductCard> related(@PathVariable Long id) {
        return service.related(id);
    }

    /** Ảnh được trình duyệt nhớ 30 ngày. Đổi ảnh thì đường dẫn đổi (?v=...) nên không bị dùng ảnh cũ. */
    @GetMapping("/{id}/image")
    public ResponseEntity<byte[]> image(@PathVariable Long id) {
        ProductImageStorage.Image img = service.image(id);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .contentType(MediaType.parseMediaType(img.contentType()))
                .body(img.data());
    }
}
