package org.project.spiti_valley.auth.repository;
import java.util.List;
import org.project.spiti_valley.auth.entity.SosStatusEvent;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SosStatusEventRepository extends JpaRepository<SosStatusEvent,Long>{ List<SosStatusEvent> findByAlertIdOrderByCreatedAtAsc(Long alertId); }
