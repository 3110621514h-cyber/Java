package edu.lab.cms.service;

import java.util.Map;

final class Row {
    private Row() {}

    static Long id(Map<String, Object> row, String key) {
        Number value = (Number) row.get(key);
        return value == null ? null : value.longValue();
    }

    static boolean enabled(Map<String, Object> row) {
        Object value = row.get("enabled");
        return Boolean.TRUE.equals(value) || (value instanceof Number && ((Number) value).intValue() != 0);
    }
}
