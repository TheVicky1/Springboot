package edu.sst.volunteershifthub.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Shared input normalization and validation helpers for services.
 */
final class InputUtils {

    private InputUtils() {
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        return value.trim();
    }

    static Set<String> normalizeTags(List<String> rawTags, String fieldName) {
        if (rawTags == null || rawTags.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must contain at least one tag");
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String tag : rawTags) {
            normalized.add(requireNonBlank(tag, fieldName + " entry"));
        }
        return normalized;
    }
}
