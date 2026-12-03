package com.petmin.learn.market;
import jakarta.persistence.*;
@Entity @Table(name="mobile_learners")
public class MobileLearner {
 @Id @Column(length=128) String uid;
 @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LONG32VARCHAR)
 @Column(nullable=false) String trialJson;
 Integer lastPosition;
 protected MobileLearner(){}
 MobileLearner(String uid,String trialJson){this.uid=uid;this.trialJson=trialJson;}
}
