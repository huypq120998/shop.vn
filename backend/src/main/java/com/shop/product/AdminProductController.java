package com.shop.product;

import com.shop.common.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Nằm dưới /api/admin: chỉ ADMIN vào được (xem SecurityConfig). */
@RestController
@RequestMapping("/api/admin/products")
public class AdminProductController {

    public record ProductRequest(
            @NotNull(message = "Chưa chọn danh mục") Long categoryId,
            @NotBlank(message = "Chưa nhập tên sản phẩm")
            @Size(max = 200, message = "Tên sản phẩm tối đa 200 ký tự") String name,
            @Size(max = 5000, message = "Mô tả tối đa 5000 ký tự") String description,
            @NotNull(message = "Chưa nhập giá") @Min(value = 0, message = "Giá không được âm")
            @Max(value = 1_000_000_000L, message = "Giá quá lớn") Long price,
            @NotNull(message = "Chưa nhập số lượng") @Min(value = 0, message = "Số lượng không được âm")
            @Max(value = 1_000_000, message = "Số lượng quá lớn") Integer stock,
            boolean active,
            Long version) {

        ProductService.ProductInput toInput() {
            return new ProductService.ProductInput(categoryId, name, description, price, stock, active, version);
        }
    }

    private final ProductService service;

    public AdminProductController(ProductService service) {
        this.service = service;
    }

    @GetMapping
    public PageResponse<ProductDetail> search(@RequestParam(defaultValue = "") String q,
                                              @RequestParam(required = false) Long categoryId,
                                              @RequestParam(required = false) Boolean active,
                                              @RequestParam(defaultValue = "0") int page,
                                              @RequestParam(defaultValue = "10") int size) {
        return service.adminSearch(q, categoryId, active, page, size);
    }

    @GetMapping("/{id}")
    public ProductDetail get(@PathVariable Long id) {
        return service.getForAdmin(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductDetail create(@Valid @RequestBody ProductRequest body) {
        return service.create(body.toInput());
    }

    @PutMapping("/{id}")
    public ProductDetail update(@PathVariable Long id, @Valid @RequestBody ProductRequest body) {
        return service.update(id, body.toInput());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }

    @PostMapping(path = "/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProductDetail uploadImage(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        return service.uploadImage(id, file);
    }
}
