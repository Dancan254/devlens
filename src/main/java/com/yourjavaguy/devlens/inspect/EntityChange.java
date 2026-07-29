package com.yourjavaguy.devlens.inspect;

import java.util.List;

public record EntityChange(
        String typeName,
        List<String> addedFields,
        List<String> removedFields,
        List<String> retypedFields) {

    public boolean isEmpty() {
        return addedFields.isEmpty() && removedFields.isEmpty() && retypedFields.isEmpty();
    }

    public String describe() {
        var parts = new StringBuilder(typeName).append(": ");
        if (!addedFields.isEmpty()) {
            parts.append("added ").append(String.join(", ", addedFields)).append("; ");
        }
        if (!removedFields.isEmpty()) {
            parts.append("removed ").append(String.join(", ", removedFields)).append("; ");
        }
        if (!retypedFields.isEmpty()) {
            parts.append("retyped ").append(String.join(", ", retypedFields));
        }
        return parts.toString().trim();
    }
}
