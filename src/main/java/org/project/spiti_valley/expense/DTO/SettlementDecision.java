package org.project.spiti_valley.expense.dto;
import jakarta.validation.constraints.Size;
public record SettlementDecision(@Size(max=1000) String note) {}
