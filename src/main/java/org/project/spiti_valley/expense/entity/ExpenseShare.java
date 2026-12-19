package org.project.spiti_valley.expense.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import org.project.spiti_valley.auth.entity.User;

@Entity
@Table(name="expense_share", uniqueConstraints=@UniqueConstraint(name="uk_expense_share_user", columnNames={"expense_id","user_id"}), indexes=@Index(name="idx_expense_share_user", columnList="user_id"))
public class ExpenseShare {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="expense_id", nullable=false) private Expense expense;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="user_id", nullable=false) private User user;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal amount;
    @Column(precision=16, scale=6) private BigDecimal ratio;
    public Long getId(){return id;} public Expense getExpense(){return expense;} public void setExpense(Expense v){expense=v;} public User getUser(){return user;} public void setUser(User v){user=v;}
    public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;} public BigDecimal getRatio(){return ratio;} public void setRatio(BigDecimal v){ratio=v;}
}
