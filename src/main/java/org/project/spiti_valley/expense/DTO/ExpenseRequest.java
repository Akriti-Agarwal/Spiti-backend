package org.project.spiti_valley.expense.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.project.spiti_valley.expense.entity.ExpenseCategory;
import org.project.spiti_valley.expense.entity.SplitMethod;

public record ExpenseRequest(@NotBlank @Size(max=160) String title,
 @NotNull @DecimalMin(value="0.01") @Digits(integer=10,fraction=2) BigDecimal amount,
 @NotNull ExpenseCategory category, @NotNull Integer paidByUserId, @NotNull LocalDate expenseDate,
 @Size(max=2000) String description, @Size(max=1000) String receiptUrl,
 @NotNull SplitMethod splitMethod, @NotEmpty @Valid List<ShareInput> shares) {
 public record ShareInput(@NotNull @Positive Integer userId, @DecimalMin("0") @Digits(integer=10,fraction=2) BigDecimal amount,
                          @DecimalMin(value="0.000001") @Digits(integer=10,fraction=6) BigDecimal ratio) {}
}
