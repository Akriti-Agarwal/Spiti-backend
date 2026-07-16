package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.SosAlert;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SosRepository extends JpaRepository<SosAlert, Long> {
}
