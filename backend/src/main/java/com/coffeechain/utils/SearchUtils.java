package com.coffeechain.utils;

public final class SearchUtils {

    private SearchUtils() {}

    /** Tạo mẫu LIKE không phân biệt hoa thường, escape % _ \ (dùng với escape char '\\'). */
    public static String likePattern(String keyword) {
        return "%" + keyword.trim().toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}