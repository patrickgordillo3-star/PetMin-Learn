package com.petmin.learn.market;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="mobile_quizzes",indexes=@Index(columnList="uid,scope"))
public class MobileQuiz {
 @Id @Column(length=36) String id;
 @Column(nullable=false,length=128) String uid;
 @Column(nullable=false,length=180) String scope;
 @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LONG32VARCHAR)
 @Column(nullable=false) String questionsJson;
 int correctMask;
 boolean closed;
 @Column(nullable=false,columnDefinition="boolean default false") boolean rewardClaimed;
 @Column(nullable=false) Instant createdAt;
 protected MobileQuiz(){}
 MobileQuiz(String id,String uid,String scope,String json){this.id=id;this.uid=uid;this.scope=scope;this.questionsJson=json;createdAt=Instant.now();}
}
