package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

final class InputSupport {

    private InputSupport() {
    }

    static String requireValidTag(String tag) {
        if (tag == null || tag.isBlank()) {
            throw new InvalidRequestException("Invalid request parameter", Map.of("tag", "Tag cannot be blank"));
        }
        String trimmed = tag.trim();
        if (trimmed.length() > 40) {
            throw new InvalidRequestException(
                    "Invalid request parameter",
                    Map.of("tag", "Tag must be 1 to 40 characters")
            );
        }
        return trimmed;
    }

    static List<String> normalizeCategories(List<String> rawCategories, String fieldName) {
        if (rawCategories == null) {
            throw new InvalidRequestException(
                    "Validation failed",
                    Map.of(fieldName, "Categories array is required")
            );
        }
        if (rawCategories.size() > 10) {
            throw new InvalidRequestException(
                    "Validation failed",
                    Map.of(fieldName, "At most 10 tags are allowed")
            );
        }

        List<String> cleaned = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < rawCategories.size(); i++) {
            String category = rawCategories.get(i);
            if (category == null || category.isBlank()) {
                throw new InvalidRequestException(
                        "Validation failed",
                        Map.of(fieldName + "[" + i + "]", "Category cannot be blank")
                );
            }
            String trimmed = category.trim();
            if (trimmed.length() > 40) {
                throw new InvalidRequestException(
                        "Validation failed",
                        Map.of(fieldName + "[" + i + "]", "Each category must be 1 to 40 characters")
                );
            }
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (seen.add(lower)) {
                cleaned.add(trimmed);
            }
        }

        return cleaned;
    }

    static Pageable buildPageable(int page, int size) {
        if (page < 0) {
            throw new InvalidRequestException("Invalid request parameter", Map.of("page", "Page must be 0 or greater"));
        }
        if (size < 1 || size > 100) {
            throw new InvalidRequestException("Invalid request parameter", Map.of("size", "Size must be between 1 and 100"));
        }
        return PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "id"));
    }
}
