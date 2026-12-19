package org.project.spiti_valley.expense.repository;
import java.util.List;
import java.util.Optional;
import org.project.spiti_valley.expense.entity.Expense;
import org.springframework.data.jpa.repository.JpaRepository;
public interface ExpenseRepository extends JpaRepository<Expense,Long> {
 List<Expense> findByTripIdOrderByExpenseDateDescIdDesc(Long tripId);
 Optional<Expense> findByIdAndTripId(Long id, Long tripId);
}
