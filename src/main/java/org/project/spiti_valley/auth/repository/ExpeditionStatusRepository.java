package org.project.spiti_valley.auth.repository;

import org.project.spiti_valley.auth.entity.ExpeditionStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface ExpeditionStatusRepository
        extends JpaRepository<ExpeditionStatus,Long>{



    ExpeditionStatus findByTrip_Id(Long tripId);



}
