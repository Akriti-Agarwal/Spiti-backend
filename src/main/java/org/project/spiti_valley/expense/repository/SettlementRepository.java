package org.project.spiti_valley.expense.repository;
import java.util.List;
import org.project.spiti_valley.expense.entity.Settlement;
import org.springframework.data.jpa.repository.JpaRepository;
public interface SettlementRepository extends JpaRepository<Settlement,Long> {
 List<Settlement> findByTripIdOrderByCreatedAtDesc(Long tripId);
 boolean existsByTripIdAndStatus(Long tripId, org.project.spiti_valley.expense.entity.SettlementStatus status);
}
