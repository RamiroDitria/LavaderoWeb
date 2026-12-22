package com.lavadero.web.lavaderos;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LavaderoRepository extends JpaRepository<Lavadero, Long> {
    Optional<Lavadero> findBySlug(String slug);

    boolean existsBySlug(String slug);
}
