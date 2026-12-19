package org.project.spiti_valley.expense.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.project.spiti_valley.auth.entity.*;
import org.project.spiti_valley.auth.repository.*;
import org.project.spiti_valley.auth.service.TripAccessService;
import org.project.spiti_valley.expense.dto.*;
import org.project.spiti_valley.expense.entity.*;
import org.project.spiti_valley.expense.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service @RequiredArgsConstructor
public class ExpenseService {
 private final ExpenseRepository expenses; private final ExpenseShareRepository shares; private final SettlementRepository settlements; private final ExpenseAuditRepository audit;
 private final TripRepository trips; private final TripMemberRepository members; private final UserRepository users; private final TripAccessService access;
 private static ResponseStatusException error(HttpStatus s,String m){return new ResponseStatusException(s,m);}
 private User actor(String email){return access.user(email);}
 private Trip trip(Long id){return trips.findById(id).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Trip not found"));}
 private User member(Long tripId,Integer userId){User u=users.findById(userId).orElseThrow(()->error(HttpStatus.BAD_REQUEST,"Unknown traveller: "+userId));
  boolean approved=members.findByUserAndTrip(u,trip(tripId)).map(m->m.getMembershipStatus()==MembershipStatus.APPROVED).orElse(false);
  if(!approved)throw error(HttpStatus.BAD_REQUEST,"All expense participants and payers must be approved members of this trip");return u;}
 private Expense expense(Long tripId,Long id){return expenses.findByIdAndTripId(id,tripId).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Expense not found for this trip"));}
 private void requireAccess(String email,Long tripId){access.requireApprovedMember(email,tripId);}

 @Transactional(readOnly=true) public List<Map<String,Object>> categories(){return Arrays.stream(ExpenseCategory.values()).map(c->Map.<String,Object>of("id",c.name(),"name",c.getDisplayName())).toList();}
 @Transactional(readOnly=true) public List<Map<String,Object>> members(Long tripId,String email){requireAccess(email,tripId);return members.findByTripIdAndMembershipStatus(tripId,MembershipStatus.APPROVED).stream().map(m->Map.<String,Object>of("userId",m.getUser().getId(),"name",m.getUser().getName(),"role",m.getTripRole().name())).toList();}
 @Transactional public Map<String,Object> create(Long tripId,ExpenseRequest r,String email){requireAccess(email,tripId);User creator=actor(email);return save(trip(tripId),null,r,creator);}
 @Transactional public Map<String,Object> update(Long tripId,Long id,ExpenseRequest r,String email){requireAccess(email,tripId);Expense e=expense(tripId,id);User u=actor(email);
  if(e.getCreatedBy().getId()!=u.getId())throw error(HttpStatus.FORBIDDEN,"Only the expense creator can edit it");
  if(settlements.existsByTripIdAndStatus(tripId,SettlementStatus.CONFIRMED))throw error(HttpStatus.CONFLICT,"Trip has confirmed settlements; financial edits are locked");
  audit(e,u,"UPDATED");
  return save(e.getTrip(),e,r,u);}
 @Transactional public void delete(Long tripId,Long id,String email){requireAccess(email,tripId);Expense e=expense(tripId,id);User u=actor(email);
  if(e.getCreatedBy().getId()!=u.getId())throw error(HttpStatus.FORBIDDEN,"Only the expense creator can delete it");
  if(settlements.existsByTripIdAndStatus(tripId,SettlementStatus.CONFIRMED)||settlements.existsByTripIdAndStatus(tripId,SettlementStatus.PENDING))throw error(HttpStatus.CONFLICT,"Expenses cannot be deleted while trip settlement history exists");audit(e,u,"DELETED");expenses.delete(e);}
 private void audit(Expense e,User actor,String action){String split=e.getShares().stream().map(s->s.getUser().getId()+":"+s.getAmount()).collect(Collectors.joining(","));ExpenseAudit a=new ExpenseAudit();a.setTrip(e.getTrip());a.setExpenseId(e.getId());a.setAction(action);a.setActor(actor);a.setSnapshot("title="+e.getTitle()+";amount="+e.getAmount()+";category="+e.getCategory()+";paidBy="+e.getPaidBy().getId()+";expenseDate="+e.getExpenseDate()+";shares="+split);audit.save(a);}
 private Map<String,Object> save(Trip trip,Expense e,ExpenseRequest r,User creator){
  Map<Integer,BigDecimal> values=SplitCalculator.calculate(r.amount(),r.splitMethod(),r.shares());
  User payer=member(trip.getId(),r.paidByUserId());Map<Integer,User> participants=new HashMap<>();values.keySet().forEach(id->participants.put(id,member(trip.getId(),id)));
  if(e==null){e=new Expense();e.setTrip(trip);e.setCreatedBy(creator);} e.setTitle(r.title().trim());e.setAmount(r.amount().setScale(2));e.setCategory(r.category());e.setPaidBy(payer);e.setExpenseDate(r.expenseDate());e.setDescription(r.description());e.setReceiptUrl(r.receiptUrl());e.setSplitMethod(r.splitMethod());
  e.replaceShares(values.entrySet().stream().map(x->{ExpenseShare s=new ExpenseShare();s.setUser(participants.get(x.getKey()));s.setAmount(x.getValue());s.setRatio(r.splitMethod()==SplitMethod.RATIO?r.shares().stream().filter(in->in.userId().equals(x.getKey())).findFirst().orElseThrow().ratio():null);return s;}).toList());
  return expenseDto(expenses.save(e));
 }
 @Transactional(readOnly=true) public List<Map<String,Object>> list(Long tripId,String email){requireAccess(email,tripId);return expenses.findByTripIdOrderByExpenseDateDescIdDesc(tripId).stream().map(this::expenseDto).toList();}
 @Transactional(readOnly=true) public Map<String,Object> get(Long tripId,Long id,String email){requireAccess(email,tripId);return expenseDto(expense(tripId,id));}
 private Map<String,Object> expenseDto(Expense e){return Map.ofEntries(Map.entry("id",e.getId()),Map.entry("tripId",e.getTrip().getId()),Map.entry("title",e.getTitle()),Map.entry("amount",e.getAmount()),Map.entry("category",e.getCategory().name()),Map.entry("categoryName",e.getCategory().getDisplayName()),Map.entry("createdBy",Map.of("userId",e.getCreatedBy().getId(),"name",e.getCreatedBy().getName())),Map.entry("paidBy",Map.of("userId",e.getPaidBy().getId(),"name",e.getPaidBy().getName())),Map.entry("expenseDate",e.getExpenseDate()),Map.entry("description",Objects.toString(e.getDescription(),"")),Map.entry("receiptUrl",Objects.toString(e.getReceiptUrl(),"")),Map.entry("splitMethod",e.getSplitMethod().name()),Map.entry("createdAt",e.getCreatedAt()),Map.entry("updatedAt",e.getUpdatedAt()),Map.entry("shares",e.getShares().stream().map(s->Map.of("userId",s.getUser().getId(),"name",s.getUser().getName(),"amount",s.getAmount(),"ratio",s.getRatio()==null?BigDecimal.ZERO:s.getRatio())).toList()));}

 @Transactional(readOnly=true) public Map<String,Object> analytics(Long tripId,String email){requireAccess(email,tripId);List<Expense> all=expenses.findByTripIdOrderByExpenseDateDescIdDesc(tripId);BigDecimal total=all.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO,BigDecimal::add);
  Map<ExpenseCategory,BigDecimal> sums=new EnumMap<>(ExpenseCategory.class);for(var c:ExpenseCategory.values())sums.put(c,BigDecimal.ZERO);all.forEach(e->sums.merge(e.getCategory(),e.getAmount(),BigDecimal::add));
  return Map.of("tripId",tripId,"totalSpent",total,"categories",Arrays.stream(ExpenseCategory.values()).map(c->Map.of("categoryId",c.name(),"categoryName",c.getDisplayName(),"totalAmount",sums.get(c),"percentage",total.signum()==0?BigDecimal.ZERO:sums.get(c).multiply(BigDecimal.valueOf(100)).divide(total,2,RoundingMode.HALF_UP))).toList());}
 @Transactional(readOnly=true) public Map<String,Object> summary(Long tripId,String email){requireAccess(email,tripId);User u=actor(email);Ledger l=ledger(tripId);return Map.of("tripId",tripId,"userId",u.getId(),"totalPaid",l.paid.getOrDefault(u.getId(),BigDecimal.ZERO),"totalShareOwed",l.owed.getOrDefault(u.getId(),BigDecimal.ZERO),"netBalance",l.net.getOrDefault(u.getId(),BigDecimal.ZERO),"signConvention","positive means others owe you; negative means you owe others");}
 @Transactional(readOnly=true) public Map<String,Object> balances(Long tripId,String email){requireAccess(email,tripId);Ledger l=ledger(tripId);List<Map<String,Object>> people=l.net.entrySet().stream().map(e->{User u=users.findById(e.getKey()).orElseThrow();return Map.<String,Object>of("userId",e.getKey(),"name",u.getName(),"totalPaid",l.paid.getOrDefault(e.getKey(),BigDecimal.ZERO),"totalShareOwed",l.owed.getOrDefault(e.getKey(),BigDecimal.ZERO),"netBalance",e.getValue());}).toList();return Map.of("tripId",tripId,"signConvention","positive means others owe you; negative means you owe others","members",people,"pendingSettlements",settlements.findByTripIdOrderByCreatedAtDesc(tripId).stream().filter(s->s.getStatus()==SettlementStatus.PENDING).map(this::settlementDto).toList(),"confirmedSettlements",settlements.findByTripIdOrderByCreatedAtDesc(tripId).stream().filter(s->s.getStatus()==SettlementStatus.CONFIRMED).map(this::settlementDto).toList(),"suggestions",suggest(l.net));}
 private static class Ledger{Map<Integer,BigDecimal>paid=new HashMap<>(),owed=new HashMap<>(),net=new HashMap<>();}
 private Ledger ledger(Long tripId){Ledger l=new Ledger();for(Expense e:expenses.findByTripIdOrderByExpenseDateDescIdDesc(tripId)){l.paid.merge(e.getPaidBy().getId(),e.getAmount(),BigDecimal::add);for(ExpenseShare s:e.getShares())l.owed.merge(s.getUser().getId(),s.getAmount(),BigDecimal::add);}
  Set<Integer>ids=new HashSet<>();ids.addAll(l.paid.keySet());ids.addAll(l.owed.keySet());for(Integer id:ids)l.net.put(id,l.paid.getOrDefault(id,BigDecimal.ZERO).subtract(l.owed.getOrDefault(id,BigDecimal.ZERO)));
  for(Settlement s:settlements.findByTripIdOrderByCreatedAtDesc(tripId))if(s.getStatus()==SettlementStatus.CONFIRMED){l.net.merge(s.getSender().getId(),s.getAmount(),BigDecimal::add);l.net.merge(s.getReceiver().getId(),s.getAmount().negate(),BigDecimal::add);}return l;}
 private List<Map<String,Object>> suggest(Map<Integer,BigDecimal> balances){var debt=new ArrayList<>(balances.entrySet().stream().filter(e->e.getValue().signum()<0).map(e->new AbstractMap.SimpleEntry<>(e.getKey(),e.getValue().negate())).toList());var credit=new ArrayList<>(balances.entrySet().stream().filter(e->e.getValue().signum()>0).toList());var out=new ArrayList<Map<String,Object>>();int i=0,j=0;while(i<debt.size()&&j<credit.size()){var d=debt.get(i);var c=credit.get(j);var a=d.getValue().min(c.getValue());out.add(Map.of("fromUserId",d.getKey(),"toUserId",c.getKey(),"amount",a));d.setValue(d.getValue().subtract(a));c.setValue(c.getValue().subtract(a));if(d.getValue().signum()==0)i++;if(c.getValue().signum()==0)j++;}return out;}

 @Transactional public Map<String,Object> recordSettlement(Long tripId,SettlementRequest r,String email){requireAccess(email,tripId);User sender=actor(email);if(sender.getId()==r.receiverUserId())throw error(HttpStatus.BAD_REQUEST,"Sender and receiver must differ");User receiver=member(tripId,r.receiverUserId());member(tripId,sender.getId());Ledger l=ledger(tripId);BigDecimal debt=l.net.getOrDefault(sender.getId(),BigDecimal.ZERO).negate();BigDecimal credit=l.net.getOrDefault(receiver.getId(),BigDecimal.ZERO);BigDecimal pendingOut=BigDecimal.ZERO,pendingIn=BigDecimal.ZERO;for(Settlement p:settlements.findByTripIdOrderByCreatedAtDesc(tripId))if(p.getStatus()==SettlementStatus.PENDING){if(p.getSender().getId()==sender.getId())pendingOut=pendingOut.add(p.getAmount());if(p.getReceiver().getId()==receiver.getId())pendingIn=pendingIn.add(p.getAmount());}BigDecimal available=debt.subtract(pendingOut).min(credit.subtract(pendingIn));if(available.signum()<=0||r.amount().compareTo(available)>0)throw error(HttpStatus.BAD_REQUEST,"Settlement exceeds the available debt or receiver credit");Settlement s=new Settlement();s.setTrip(trip(tripId));s.setSender(sender);s.setReceiver(receiver);s.setAmount(r.amount().setScale(2));s.setPaymentDate(r.paymentDate());s.setPaymentMethod(r.paymentMethod());s.setReferenceNote(r.referenceNote());return settlementDto(settlements.save(s));}
 @Transactional public Map<String,Object> decide(Long tripId,Long id,boolean confirm,String note,String email){requireAccess(email,tripId);Settlement s=settlements.findById(id).filter(x->x.getTrip().getId().equals(tripId)).orElseThrow(()->error(HttpStatus.NOT_FOUND,"Settlement not found"));User u=actor(email);if(s.getReceiver().getId()!=u.getId())throw error(HttpStatus.FORBIDDEN,"Only the receiver can confirm or reject this settlement");if(s.getStatus()!=SettlementStatus.PENDING)throw error(HttpStatus.CONFLICT,"Only pending settlements can be decided");s.setStatus(confirm?SettlementStatus.CONFIRMED:SettlementStatus.REJECTED);if(note!=null&&!note.isBlank())s.setReferenceNote((s.getReferenceNote()==null?"":s.getReferenceNote()+" | ")+"Receiver: "+note);return settlementDto(settlements.save(s));}
 @Transactional(readOnly=true) public List<Map<String,Object>> settlementHistory(Long tripId,String email){requireAccess(email,tripId);return settlements.findByTripIdOrderByCreatedAtDesc(tripId).stream().map(this::settlementDto).toList();}
 private Map<String,Object> settlementDto(Settlement s){return Map.ofEntries(Map.entry("id",s.getId()),Map.entry("tripId",s.getTrip().getId()),Map.entry("sender",Map.of("userId",s.getSender().getId(),"name",s.getSender().getName())),Map.entry("receiver",Map.of("userId",s.getReceiver().getId(),"name",s.getReceiver().getName())),Map.entry("amount",s.getAmount()),Map.entry("paymentDate",s.getPaymentDate()),Map.entry("paymentMethod",s.getPaymentMethod().name()),Map.entry("referenceNote",Objects.toString(s.getReferenceNote(),"")),Map.entry("status",s.getStatus().name()),Map.entry("createdAt",s.getCreatedAt()),Map.entry("updatedAt",s.getUpdatedAt()));}
}
