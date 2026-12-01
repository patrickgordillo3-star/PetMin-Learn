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
 protected PurchaseOrder(){}
 public PurchaseOrder(String id,String uid,String request,StorePackage pack){this.id=id;this.firebaseUid=uid;this.requestId=request;this.pack=pack;this.amount=pack.getPrice();this.currency=pack.getCurrency();}
 public String getId(){return id;} public String getFirebaseUid(){return firebaseUid;} public StorePackage getPack(){return pack;}
 public String getStatus(){return status;} public String getMode(){return mode;} public BigDecimal getAmount(){return amount;}
 public String getCurrency(){return currency;} public Instant getCreatedAt(){return createdAt;}
 public void confirmDemo(boolean approved){
  String target=approved?"APPROVED":"DECLINED";
  if(!status.equals("PENDING")&&!status.equals(target))throw new IllegalArgumentException("Esta orden ya tiene otro resultado; crea una nueva compra de prueba.");
  status=target;
 }
}