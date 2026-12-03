package com.petmin.learn.store;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
@Entity @Table(name="store_purchase_orders",uniqueConstraints=@UniqueConstraint(columnNames={"firebase_uid","request_id"}))
public class PurchaseOrder {
 @Id @Column(length=36) private String id;
 @Column(name="firebase_uid",nullable=false,length=128) private String firebaseUid;
 @Column(name="request_id",nullable=false,length=36) private String requestId;
 @ManyToOne(fetch=FetchType.LAZY,optional=false) private StorePackage pack;
 @Column(nullable=false,length=20) private String status="PENDING";
 @Column(nullable=false,length=10) private String mode="DEMO";
 @Column(nullable=false,precision=12,scale=2) private BigDecimal amount;
 @Column(nullable=false,length=3) private String currency;
 @Column(nullable=false) private Instant createdAt=Instant.now();
 @Column(length=64,unique=true) private String providerOrderId;
 @Column(length=2048) private String checkoutUrl;
 private Instant providerCheckedAt;
 @Column(length=40) private String reviewedBy;
 private Instant reviewedAt;
 protected PurchaseOrder(){}
 public PurchaseOrder(String id,String uid,String request,StorePackage pack){this.id=id;this.firebaseUid=uid;this.requestId=request;this.pack=pack;this.amount=pack.getPrice();this.currency=pack.getCurrency();}
 PurchaseOrder(String id,String uid,String request,StorePackage pack,String mode){this(id,uid,request,pack);this.mode=mode;}
 public String getId(){return id;} public String getFirebaseUid(){return firebaseUid;} public StorePackage getPack(){return pack;}
 public String getStatus(){return status;} public String getMode(){return mode;} public BigDecimal getAmount(){return amount;}
 public String getCurrency(){return currency;} public Instant getCreatedAt(){return createdAt;}
 public String getReviewedBy(){return reviewedBy;}
 public Instant getReviewedAt(){return reviewedAt;}
 String providerOrderId(){return providerOrderId;}
 String checkoutUrl(){return checkoutUrl;}
 void markProviderCheck(){providerCheckedAt=Instant.now();}
 void attachProviderOrder(String remoteId,String url){
  if(providerOrderId!=null&&!providerOrderId.equals(remoteId))throw new IllegalStateException("La orden ya tiene otro identificador de Mercado Pago.");
  providerOrderId=remoteId;checkoutUrl=url;
 }
 void recordProviderStatus(String next){
  if(status.equals("REVOKED"))return;
  if(next.equals("REVOKED")||next.equals("APPROVED")||status.equals("PENDING"))status=next;
 }
 void reviewDemo(String reviewer,boolean approved){
  if(!"DEMO".equals(mode))throw new IllegalArgumentException("Esta orden solo puede confirmarla la pasarela de pago.");
  String target=approved?"APPROVED":"DECLINED";
  if(status.equals(target))return;
  if(!status.equals("PENDING"))throw new IllegalArgumentException("La orden ya fue revisada con otro resultado.");
  status=target;reviewedBy=reviewer;reviewedAt=Instant.now();
 }
}
