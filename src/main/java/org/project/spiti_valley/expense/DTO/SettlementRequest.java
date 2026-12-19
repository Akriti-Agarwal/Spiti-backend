package org.project.spiti_valley.expense.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.project.spiti_valley.expense.entity.PaymentMethod;
public record SettlementRequest(@NotNull @Positive Integer receiverUserId,
 @NotNull @DecimalMin(value="0.01") @Digits(integer=10,fraction=2) BigDecimal amount,
 @NotNull LocalDate paymentDate, @NotNull PaymentMethod paymentMethod, @Size(max=1000) String referenceNote) {}
