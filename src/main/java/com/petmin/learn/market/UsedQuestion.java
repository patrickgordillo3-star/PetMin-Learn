package com.petmin.learn.market;
import jakarta.persistence.*;
import java.time.Instant;
@Entity @Table(name="used_questions",uniqueConstraints={@UniqueConstraint(columnNames={"uid","fingerprint"}),@UniqueConstraint(columnNames={"uid","question_id"})},indexes=@Index(columnList="uid,usedAt"))
public class UsedQuestion {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) Long id;
 @Column(nullable=false,length=128) String uid;
 @Column(nullable=false,length=64) String fingerprint;
 @Column(nullable=false,length=36) String quizId;
 @Column(nullable=false) long questionId;
 @Column(nullable=false,length=500) String prompt;
 @Column(nullable=false,length=120) String topic;
 @Column(nullable=false) Instant usedAt;
 boolean correct;
 protected UsedQuestion(){}
 UsedQuestion(String uid,String fingerprint,String quizId,long questionId,String prompt,String topic,boolean correct){
  this.uid=uid;this.fingerprint=fingerprint;this.quizId=quizId;this.questionId=questionId;this.prompt=prompt;this.topic=topic;this.correct=correct;usedAt=Instant.now();
 }
}
