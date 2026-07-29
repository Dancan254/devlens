package com.yourjavaguy.devlens.inspect;

import java.util.Map;

public record PersistentEntity(String typeName, String tableName, Map<String, String> fieldTypes) {
}
