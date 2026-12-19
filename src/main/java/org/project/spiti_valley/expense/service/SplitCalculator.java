package org.project.spiti_valley.expense.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import org.project.spiti_valley.expense.dto.ExpenseRequest;
import org.project.spiti_valley.expense.entity.SplitMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public final class SplitCalculator {
 private SplitCalculator() {}
 public static Map<Integer,BigDecimal> calculate(BigDecimal total, SplitMethod method, List<ExpenseRequest.ShareInput> inputs) {
  if(total==null || total.signum()<=0 || total.scale()>2) throw bad("Total must be positive with at most two decimal places");
  if(inputs==null || inputs.isEmpty()) throw bad("At least one participant is required");
  var sorted=new ArrayList<>(inputs); sorted.sort(Comparator.comparing(ExpenseRequest.ShareInput::userId));
  var ids=new HashSet<Integer>(); for(var in:sorted) if(!ids.add(in.userId())) throw bad("Duplicate share participant");
  var result=new LinkedHashMap<Integer,BigDecimal>();
  BigDecimal cents=total.movePointRight(2);
  if(cents.stripTrailingZeros().scale()>0) throw bad("Total must be in whole paise");
  if(method==SplitMethod.EQUAL) {
   if(sorted.stream().anyMatch(i->i.amount()!=null || i.ratio()!=null)) throw bad("Equal split does not accept amount or ratio values");
   long each=cents.longValueExact()/sorted.size(), remainder=cents.longValueExact()%sorted.size();
   for(int i=0;i<sorted.size();i++) result.put(sorted.get(i).userId(),BigDecimal.valueOf(each+(i<remainder?1:0),2));
  } else if(method==SplitMethod.CUSTOM) {
   long sum=0; for(var i:sorted){ if(i.amount()==null || i.amount().signum()<0 || i.amount().scale()>2 || i.ratio()!=null) throw bad("Custom split requires a non-negative amount to two decimal places for every participant"); sum=Math.addExact(sum,i.amount().movePointRight(2).longValueExact()); result.put(i.userId(),i.amount().setScale(2)); }
   if(sum!=cents.longValueExact()) throw bad("Custom shares must sum exactly to the expense total");
  } else if(method==SplitMethod.RATIO) {
   BigDecimal sum=BigDecimal.ZERO; for(var i:sorted){if(i.ratio()==null || i.ratio().signum()<=0 || i.amount()!=null)throw bad("Ratio split requires a positive ratio for every participant");sum=sum.add(i.ratio());}
   long totalCents=cents.longValueExact(), assigned=0; var fractions=new ArrayList<Map.Entry<Integer,BigDecimal>>();
   for(var i:sorted){BigDecimal exact=BigDecimal.valueOf(totalCents).multiply(i.ratio()).divide(sum,12,RoundingMode.DOWN); long base=exact.setScale(0,RoundingMode.DOWN).longValueExact(); assigned+=base; result.put(i.userId(),BigDecimal.valueOf(base,2)); fractions.add(Map.entry(i.userId(),exact.subtract(BigDecimal.valueOf(base))));}
   long remaining=totalCents-assigned; fractions.sort(Map.Entry.<Integer,BigDecimal>comparingByValue().reversed().thenComparing(Map.Entry::getKey));
   for(int i=0;i<remaining;i++){Integer id=fractions.get(i%fractions.size()).getKey();result.put(id,result.get(id).add(new BigDecimal("0.01")));}
  } else throw bad("Unsupported split method");
  return result;
 }
 private static ResponseStatusException bad(String message){return new ResponseStatusException(HttpStatus.BAD_REQUEST,message);}
}
