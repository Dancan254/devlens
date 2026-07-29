package com.yourjavaguy.devlens.inspect;

import java.util.List;

public record SpringComponent(String typeName, ComponentRole role, List<String> dependencies) {
}
