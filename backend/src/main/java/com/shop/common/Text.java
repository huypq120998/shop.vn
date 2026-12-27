package com.shop.common;

import java.util.Locale;

/** Vài hàm xử lý chữ dùng chung. */
public final class Text {
    private Text() {}

    /** Chuỗi null thành rỗng, rồi bỏ dấu cách ở hai đầu. */
    public static String clean(String s) {
        return s == null ? "" : s.strip();
    }

    /** "Áo Thun" thành "%áo thun%" cho câu LIKE. Ký tự % và _ người dùng gõ được coi là chữ thường. */
    public static String likePattern(String q) {
        String escaped = clean(q).toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
