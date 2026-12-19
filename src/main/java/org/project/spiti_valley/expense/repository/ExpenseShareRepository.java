package org.project.spiti_valley.expense.repository;
import java.util.List;
import org.project.spiti_valley.expense.entity.ExpenseShare;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ExpenseShareRepository extends JpaRepository<ExpenseShare,Long> {
 List<ExpenseShare> findByExpenseTripId(Long tripId);
}
