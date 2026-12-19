package org.project.spiti_valley.expense.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;
@Entity @Table(name="expense_audit", indexes=@Index(name="idx_expense_audit_trip",columnList="trip_id, changed_at"))
public class ExpenseAudit {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="trip_id",nullable=false) private Trip trip;
 @Column(name="expense_id",nullable=false) private Long expenseId;
 @Column(nullable=false,length=12) private String action;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="actor_id",nullable=false) private User actor;
 @Column(name="snapshot",nullable=false,columnDefinition="text") private String snapshot;
 @Column(name="changed_at",nullable=false) private LocalDateTime changedAt;
 @PrePersist void create(){if(changedAt==null)changedAt=LocalDateTime.now();}
 public void setTrip(Trip v){trip=v;} public void setExpenseId(Long v){expenseId=v;} public void setAction(String v){action=v;} public void setActor(User v){actor=v;} public void setSnapshot(String v){snapshot=v;}
}
