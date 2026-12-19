package org.project.spiti_valley.expense.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.expense.dto.*;
import org.project.spiti_valley.expense.service.ExpenseService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController @RequestMapping("/api/trips/{tripId}") @RequiredArgsConstructor
public class ExpenseController {
 private final ExpenseService service;
 @GetMapping("/expense-categories") public List<Map<String,Object>> categories(){return service.categories();}
 @GetMapping("/expense-members") public List<Map<String,Object>> members(@PathVariable Long tripId,Authentication auth){return service.members(tripId,auth.getName());}
 @PostMapping("/expenses") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> create(@PathVariable Long tripId,@Valid @RequestBody ExpenseRequest request,Authentication auth){return service.create(tripId,request,auth.getName());}
 @GetMapping("/expenses") public List<Map<String,Object>> list(@PathVariable Long tripId,Authentication auth){return service.list(tripId,auth.getName());}
 @GetMapping("/expenses/{expenseId}") public Map<String,Object> get(@PathVariable Long tripId,@PathVariable Long expenseId,Authentication auth){return service.get(tripId,expenseId,auth.getName());}
 @PutMapping("/expenses/{expenseId}") public Map<String,Object> update(@PathVariable Long tripId,@PathVariable Long expenseId,@Valid @RequestBody ExpenseRequest request,Authentication auth){return service.update(tripId,expenseId,request,auth.getName());}
 @DeleteMapping("/expenses/{expenseId}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long tripId,@PathVariable Long expenseId,Authentication auth){service.delete(tripId,expenseId,auth.getName());}
 @GetMapping("/expenses/summary/me") public Map<String,Object> summary(@PathVariable Long tripId,Authentication auth){return service.summary(tripId,auth.getName());}
 @GetMapping("/expenses/summary") public Map<String,Object> analytics(@PathVariable Long tripId,Authentication auth){return service.analytics(tripId,auth.getName());}
 @GetMapping("/balances") public Map<String,Object> balances(@PathVariable Long tripId,Authentication auth){return service.balances(tripId,auth.getName());}
 @PostMapping("/settlements") @ResponseStatus(HttpStatus.CREATED) public Map<String,Object> settle(@PathVariable Long tripId,@Valid @RequestBody SettlementRequest request,Authentication auth){return service.recordSettlement(tripId,request,auth.getName());}
 @PostMapping("/settlements/{settlementId}/confirm") public Map<String,Object> confirm(@PathVariable Long tripId,@PathVariable Long settlementId,@Valid @RequestBody(required=false) SettlementDecision decision,Authentication auth){return service.decide(tripId,settlementId,true,decision==null?null:decision.note(),auth.getName());}
 @PostMapping("/settlements/{settlementId}/reject") public Map<String,Object> reject(@PathVariable Long tripId,@PathVariable Long settlementId,@Valid @RequestBody(required=false) SettlementDecision decision,Authentication auth){return service.decide(tripId,settlementId,false,decision==null?null:decision.note(),auth.getName());}
 @GetMapping("/settlements") public List<Map<String,Object>> settlements(@PathVariable Long tripId,Authentication auth){return service.settlementHistory(tripId,auth.getName());}
}
