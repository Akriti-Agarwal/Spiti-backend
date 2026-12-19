package org.project.spiti_valley.expense;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.project.spiti_valley.expense.dto.ExpenseRequest.ShareInput;
import org.project.spiti_valley.expense.entity.SplitMethod;
import org.project.spiti_valley.expense.service.SplitCalculator;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

class SplitCalculatorTest {
 @Test void equalSplitAllocatesRemainderByAscendingUserId(){var result=SplitCalculator.calculate(new BigDecimal("10.00"),SplitMethod.EQUAL,List.of(new ShareInput(9,null,null),new ShareInput(2,null,null),new ShareInput(5,null,null)));assertEquals(new BigDecimal("3.34"),result.get(2));assertEquals(new BigDecimal("3.33"),result.get(5));assertEquals(new BigDecimal("3.33"),result.get(9));}
 @Test void ratioSplitUsesLargestRemainderAndExactTotal(){var result=SplitCalculator.calculate(new BigDecimal("10.00"),SplitMethod.RATIO,List.of(new ShareInput(1,null,new BigDecimal("1")),new ShareInput(2,null,new BigDecimal("1")),new ShareInput(3,null,new BigDecimal("1"))));assertEquals(new BigDecimal("10.00"),result.values().stream().reduce(BigDecimal.ZERO,BigDecimal::add));assertEquals(new BigDecimal("3.34"),result.get(1));}
 @Test void customSplitRequiresExactSum(){var result=SplitCalculator.calculate(new BigDecimal("12.30"),SplitMethod.CUSTOM,List.of(new ShareInput(1,new BigDecimal("7.30"),null),new ShareInput(2,new BigDecimal("5.00"),null)));assertEquals(new BigDecimal("12.30"),result.values().stream().reduce(BigDecimal.ZERO,BigDecimal::add));}
 @Test void rejectsCustomMismatchDuplicatesAndFractionalPaise(){assertThrows(ResponseStatusException.class,()->SplitCalculator.calculate(new BigDecimal("10.00"),SplitMethod.CUSTOM,List.of(new ShareInput(1,new BigDecimal("9.99"),null))));assertThrows(ResponseStatusException.class,()->SplitCalculator.calculate(new BigDecimal("10"),SplitMethod.EQUAL,List.of(new ShareInput(1,null,null),new ShareInput(1,null,null))));assertThrows(ResponseStatusException.class,()->SplitCalculator.calculate(new BigDecimal("1.001"),SplitMethod.EQUAL,List.of(new ShareInput(1,null,null))));}
}
