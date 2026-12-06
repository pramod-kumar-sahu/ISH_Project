package com.ish.eligibility.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * Safely serializes/deserializes JSON columns across MySQL JSON and H2 MODE=MYSQL textual JSON wrapping.
 */
@Component
@RequiredArgsConstructor
public class JsonColumnHelper {

    private final ObjectMapper objectMapper;

    public String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("Failed to serialize JSON column payload", ex);
        }
    }

    public <T> T readJson(String rawJson, TypeReference<T> typeRef, T fallback) {
        if (rawJson == null || rawJson.isBlank()) {
            return fallback;
        }
        try {
            JsonNode node = objectMapper.readTree(rawJson);
            int guard = 0;
            while (node != null && node.isTextual() && guard++ < 5) {
                node = objectMapper.readTree(node.asText());
            }
            if (node == null || node.isNull()) {
                return fallback;
            }
            return objectMapper.convertValue(node, typeRef);
        } catch (Exception ex) {
            return fallback;
        }
    }
}
