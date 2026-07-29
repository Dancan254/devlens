package com.yourjavaguy.devlens.architecture;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.repository.ListCrudRepository;

public interface RepositoryArchitectureRepository extends ListCrudRepository<RepositoryArchitecture, UUID> {

    Optional<RepositoryArchitecture> findByRepositoryAndRef(String repository, String ref);
}
