package org.project.spiti_valley.expense.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;

@Entity
@Table(name="trip_expense", indexes={@Index(name="idx_expense_trip_date", columnList="trip_id, expense_date")})
public class Expense {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="trip_id", nullable=false) private Trip trip;
    @Column(nullable=false, length=160) private String title;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=40) private ExpenseCategory category;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="created_by", nullable=false) private User createdBy;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="paid_by", nullable=false) private User paidBy;
    @Column(name="expense_date", nullable=false) private LocalDate expenseDate;
    @Column(length=2000) private String description;
    @Column(name="receipt_url", length=1000) private String receiptUrl;
    @Enumerated(EnumType.STRING) @Column(name="split_method", nullable=false, length=12) private SplitMethod splitMethod;
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
    @OneToMany(mappedBy="expense", cascade=CascadeType.ALL, orphanRemoval=true) private List<ExpenseShare> shares=new ArrayList<>();
    @PrePersist void create(){var n=LocalDateTime.now(); if(createdAt==null)createdAt=n; updatedAt=n;}
    @PreUpdate void update(){updatedAt=LocalDateTime.now();}
    public Long getId(){return id;} public Trip getTrip(){return trip;} public void setTrip(Trip v){trip=v;}
    public String getTitle(){return title;} public void setTitle(String v){title=v;} public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;}
    public ExpenseCategory getCategory(){return category;} public void setCategory(ExpenseCategory v){category=v;} public User getCreatedBy(){return createdBy;} public void setCreatedBy(User v){createdBy=v;}
    public User getPaidBy(){return paidBy;} public void setPaidBy(User v){paidBy=v;} public LocalDate getExpenseDate(){return expenseDate;} public void setExpenseDate(LocalDate v){expenseDate=v;}
    public String getDescription(){return description;} public void setDescription(String v){description=v;} public String getReceiptUrl(){return receiptUrl;} public void setReceiptUrl(String v){receiptUrl=v;}
    public SplitMethod getSplitMethod(){return splitMethod;} public void setSplitMethod(SplitMethod v){splitMethod=v;} public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
    public List<ExpenseShare> getShares(){return shares;} public void replaceShares(List<ExpenseShare> values){shares.clear(); values.forEach(s->{s.setExpense(this);shares.add(s);});}
}
