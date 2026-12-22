package edu.sst.campusequipmentlending.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class InputSupport {

    private InputSupport() {
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " cannot be blank");
        }
        return value.trim();
    }

    static List<String> normalizeCategories(List<String> rawCategories) {
        if (rawCategories == null || rawCategories.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one category is required");
        }

        List<String> cleaned = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (String category : rawCategories) {
            if (category == null || category.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category cannot be blank");
            }
            String trimmed = category.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seen.add(lower)) {
                cleaned.add(trimmed);
            }
        }

        return cleaned;
    }
}
