package org.project.spiti_valley.location.repository;

import org.project.spiti_valley.location.entity.Location;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LocationRepositoryFile
        extends JpaRepository<Location,Long> {

    List<Location> findByTrip_Id(Long tripId);

    Optional<Location> findByTrip_IdAndUser_Id(
            Long tripId,
            Integer userId
    );
}
