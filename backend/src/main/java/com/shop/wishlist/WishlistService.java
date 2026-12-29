package com.shop.wishlist;

import com.shop.product.Product;
import com.shop.product.ProductCard;
import com.shop.product.ProductService;
import com.shop.user.User;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class WishlistService {
    private final WishlistRepository wishlist;
    private final ProductService products;

    public WishlistService(WishlistRepository wishlist, ProductService products) {
        this.wishlist = wishlist;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<ProductCard> list(User me) {
        return wishlist.findByUserWithProduct(me.getId()).stream()
                .map(w -> ProductCard.from(w.getProduct()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<Long> productIds(User me) {
        return wishlist.findProductIds(me.getId());
    }

    /** Đã thích rồi thì thôi, không báo lỗi: bấm 2 lần kết quả vẫn như 1 lần. */
    public void add(Long productId, User me) {
        if (wishlist.existsByUser_IdAndProduct_Id(me.getId(), productId)) {
            return;
        }
        Product p = products.require(productId);   // không có sản phẩm thì lỗi 404
        wishlist.save(new WishlistItem(me, p));
    }

    public void remove(Long productId, User me) {
        wishlist.deleteOne(me.getId(), productId);
    }
}