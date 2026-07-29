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
        var parts = new java.util.ArrayList<String>();
        if (!addedFields.isEmpty()) {
            parts.add("added " + String.join(", ", addedFields));
        }
        if (!removedFields.isEmpty()) {
            parts.add("removed " + String.join(", ", removedFields));
        }
        if (!retypedFields.isEmpty()) {
            parts.add("retyped " + String.join(", ", retypedFields));
        }
        return typeName + ": " + String.join("; ", parts);
    }
}
