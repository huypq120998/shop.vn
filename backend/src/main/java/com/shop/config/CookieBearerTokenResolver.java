package com.shop.config;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Set;
import org.springframework.security.oauth2.server.resource.web.BearerTokenResolver;
import org.springframework.security.oauth2.server.resource.web.DefaultBearerTokenResolver;

/**
 * Chỉ cho Spring Security biết lấy JWT ở đâu: header "Authorization: Bearer ..." (dùng cho Swagger, Postman)
 * hoặc cookie access_token (dùng cho trang web).
 */
public class CookieBearerTokenResolver implements BearerTokenResolver {

    /** Những chỗ không cần biết ai đang gọi. Bỏ qua token ở đây để token cũ, hỏng không chặn được đăng nhập lại. */
    private static final Set<String> IGNORE = Set.of("/api/auth/login", "/api/auth/register", "/api/auth/logout");

    private final DefaultBearerTokenResolver headerResolver = new DefaultBearerTokenResolver();

    @Override
    public String resolve(HttpServletRequest request) {
        String path = request.getRequestURI();
        if (IGNORE.contains(path)) {
            return null;
        }
        // Xem sản phẩm, danh mục: công khai, không cần token
        if ("GET".equals(request.getMethod())
                && (path.startsWith("/api/products") || path.startsWith("/api/categories"))) {
            return null;
        }
        String fromHeader = headerResolver.resolve(request);
        if (fromHeader != null) {
            return fromHeader;
        }
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (JwtService.COOKIE.equals(cookie.getName()) && !cookie.getValue().isBlank()) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
