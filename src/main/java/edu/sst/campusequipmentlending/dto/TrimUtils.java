package edu.sst.campusequipmentlending.dto;

import java.util.ArrayList;
import java.util.List;

final class TrimUtils {

    private TrimUtils() {
    }

    static String trim(String value) {
        return value == null ? null : value.trim();
    }

    static List<String> trimList(List<String> values) {
        if (values == null) {
            return null;
        }
        List<String> trimmed = new ArrayList<>(values.size());
        for (String value : values) {
            trimmed.add(value == null ? null : value.trim());
        }
        return trimmed;
    }
}
