package com.placement.tracker.config;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.placement.tracker.util.InputSanitizer;
import org.springframework.boot.jackson.JsonComponent;

import java.io.IOException;
import java.util.Set;

/**
 * Global Jackson String deserializer that sanitizes incoming JSON strings
 * while leaving passwords and opaque security tokens untouched.
 */
@JsonComponent
public class SanitizingStringDeserializer extends JsonDeserializer<String> {

    private static final Set<String> RAW_FIELDS = Set.of(
            "password", "newPassword", "currentPassword",
            "token", "refreshToken", "registrationSecret"
    );

    @Override
    public String deserialize(JsonParser p, DeserializationContext ctxt) throws IOException {
        String value = p.getValueAsString();
        if (value == null) {
            return null;
        }
        String fieldName = p.currentName();
        if (fieldName != null && RAW_FIELDS.contains(fieldName)) {
            return value;
        }
        return InputSanitizer.sanitize(value);
    }
}
