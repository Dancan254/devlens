package com.yourjavaguy.devlens.github;

import com.yourjavaguy.devlens.common.InvalidRepositoryException;

public record RepositoryCoordinates(String owner, String name) {

    public static RepositoryCoordinates parse(String repository) {
        if (repository == null || repository.isBlank()) {
            throw new InvalidRepositoryException(String.valueOf(repository));
        }
        var parts = repository.trim().split("/");
        if (parts.length != 2 || parts[0].isBlank() || parts[1].isBlank()) {
            throw new InvalidRepositoryException(repository);
        }
        return new RepositoryCoordinates(parts[0], parts[1]);
    }

    public String fullName() {
        return owner + "/" + name;
    }
}
