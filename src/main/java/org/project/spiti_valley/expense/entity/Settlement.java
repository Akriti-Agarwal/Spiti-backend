package org.project.spiti_valley.expense.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.project.spiti_valley.auth.entity.Trip;
import org.project.spiti_valley.auth.entity.User;

@Entity
@Table(name="trip_settlement", indexes={@Index(name="idx_settlement_trip_status", columnList="trip_id, status")})
public class Settlement {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="trip_id", nullable=false) private Trip trip;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="sender_id", nullable=false) private User sender;
    @ManyToOne(fetch=FetchType.LAZY, optional=false) @JoinColumn(name="receiver_id", nullable=false) private User receiver;
    @Column(nullable=false, precision=12, scale=2) private BigDecimal amount;
    @Column(name="payment_date", nullable=false) private LocalDate paymentDate;
    @Enumerated(EnumType.STRING) @Column(name="payment_method", nullable=false, length=20) private PaymentMethod paymentMethod;
    @Column(name="reference_note", length=1000) private String referenceNote;
    @Enumerated(EnumType.STRING) @Column(nullable=false, length=12) private SettlementStatus status=SettlementStatus.PENDING;
    @Column(name="created_at", nullable=false) private LocalDateTime createdAt;
    @Column(name="updated_at", nullable=false) private LocalDateTime updatedAt;
    @PrePersist void create(){var n=LocalDateTime.now();if(createdAt==null)createdAt=n;updatedAt=n;}
    @PreUpdate void update(){updatedAt=LocalDateTime.now();}
    public Long getId(){return id;} public Trip getTrip(){return trip;} public void setTrip(Trip v){trip=v;} public User getSender(){return sender;} public void setSender(User v){sender=v;}
    public User getReceiver(){return receiver;} public void setReceiver(User v){receiver=v;} public BigDecimal getAmount(){return amount;} public void setAmount(BigDecimal v){amount=v;}
    public LocalDate getPaymentDate(){return paymentDate;} public void setPaymentDate(LocalDate v){paymentDate=v;} public PaymentMethod getPaymentMethod(){return paymentMethod;} public void setPaymentMethod(PaymentMethod v){paymentMethod=v;}
    public String getReferenceNote(){return referenceNote;} public void setReferenceNote(String v){referenceNote=v;} public SettlementStatus getStatus(){return status;} public void setStatus(SettlementStatus v){status=v;}
    public LocalDateTime getCreatedAt(){return createdAt;} public LocalDateTime getUpdatedAt(){return updatedAt;}
}
