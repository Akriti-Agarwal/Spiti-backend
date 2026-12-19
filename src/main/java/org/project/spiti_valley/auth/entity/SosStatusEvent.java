package org.project.spiti_valley.auth.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="sos_status_events", indexes=@Index(name="idx_sos_event_alert_time",columnList="alert_id, created_at"))
public class SosStatusEvent {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="alert_id",nullable=false) private SosAlert alert;
 @Enumerated(EnumType.STRING) @Column(name="previous_status",length=32) private SosAlert.Status previousStatus;
 @Enumerated(EnumType.STRING) @Column(name="new_status",nullable=false,length=32) private SosAlert.Status newStatus;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="actor_id",nullable=false) private User actor;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt;
 protected SosStatusEvent(){}
 public SosStatusEvent(SosAlert alert,SosAlert.Status previous,SosAlert.Status next,User actor){this.alert=alert;this.previousStatus=previous;this.newStatus=next;this.actor=actor;this.createdAt=LocalDateTime.now();}
 public Long getId(){return id;} public SosAlert getAlert(){return alert;} public SosAlert.Status getPreviousStatus(){return previousStatus;} public SosAlert.Status getNewStatus(){return newStatus;} public User getActor(){return actor;} public LocalDateTime getCreatedAt(){return createdAt;}
}
