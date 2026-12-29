package com.shop.wishlist;

import com.shop.product.ProductCard;
import com.shop.user.CurrentUser;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {
    private final WishlistService service;
    private final CurrentUser currentUser;

    public WishlistController(WishlistService service, CurrentUser currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @GetMapping
    public List<ProductCard> list(Principal principal) {
        return service.list(currentUser.get(principal));
    }

    @GetMapping("/ids")
    public List<Long> ids(Principal principal) {
        return service.productIds(currentUser.get(principal));
    }

    @PutMapping("/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void add(@PathVariable Long productId, Principal principal) {
        service.add(productId, currentUser.get(principal));
    }

    @DeleteMapping("/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(@PathVariable Long productId, Principal principal) {
        service.remove(productId, currentUser.get(principal));
    }
}