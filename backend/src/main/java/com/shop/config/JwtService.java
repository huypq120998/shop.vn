package com.shop.config;

import com.shop.user.User;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

/**
 * Tạo JWT và cookie chứa nó.
 *
 * JWT (JSON Web Token) giống một tấm vé có chữ ký: ghi "người này là user 5, vai trò ADMIN, hết hạn lúc...".
 * Server ký bằng khóa bí mật. Lần sau nhận lại vé, server chỉ cần kiểm tra chữ ký là tin,
 * KHÔNG phải tra database hay nhớ gì trong RAM. Vì vậy chạy lại backend không bị đăng xuất.
 */
@Service
public class JwtService {
    public static final String COOKIE = "access_token";
    private static final Duration TTL = Duration.ofDays(1);

    private final JwtEncoder encoder;
    private final boolean secureCookie;

    public JwtService(JwtEncoder encoder, @Value("${app.cookie-secure}") boolean secureCookie) {
        this.encoder = encoder;
        this.secureCookie = secureCookie;
    }

    public String createToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("shopvn")
                .issuedAt(now)
                .expiresAt(now.plus(TTL))
                .subject(String.valueOf(user.getId()))           // ai
                .claim("roles", List.of(user.getRole().name()))   // được làm gì
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    /**
     * Cất JWT trong cookie HttpOnly thay vì localStorage:
     * JavaScript (kể cả mã độc chèn vào trang) không đọc được.
     * SameSite=Strict: trang web khác không gửi kèm được cookie này (chống CSRF).
     */
    public ResponseCookie cookie(String token) {
        return ResponseCookie.from(COOKIE, token)
                .httpOnly(true).secure(secureCookie).sameSite("Strict").path("/").maxAge(TTL)
                .build();
    }

    public ResponseCookie clearCookie() {
        return ResponseCookie.from(COOKIE, "")
                .httpOnly(true).secure(secureCookie).sameSite("Strict").path("/").maxAge(0)
                .build();
    }
}
