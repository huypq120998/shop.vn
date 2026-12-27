package com.shop.category;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
public class CategoryController {

    public record CategoryRequest(
            @NotBlank(message = "Chưa nhập tên danh mục")
            @Size(max = 100, message = "Tên danh mục tối đa 100 ký tự") String name) {}

    private final CategoryService service;

    public CategoryController(CategoryService service) {
        this.service = service;
    }

    /** Công khai: ai cũng xem được. */
    @GetMapping("/api/categories")
    public List<CategoryResponse> list() {
        return service.list();
    }

    // Từ đây trở xuống nằm dưới /api/admin: SecurityConfig chỉ cho ADMIN vào

    @PostMapping("/api/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest body) {
        Category c = service.create(body.name());
        return new CategoryResponse(c.getId(), c.getName(), 0L);
    }

    @PutMapping("/api/admin/categories/{id}")
    public CategoryResponse rename(@PathVariable Long id, @Valid @RequestBody CategoryRequest body) {
        Category c = service.rename(id, body.name());
        return new CategoryResponse(c.getId(), c.getName(), null);
    }

    @DeleteMapping("/api/admin/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
