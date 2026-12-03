package com.petmin.learn.store;
import jakarta.persistence.*;
import java.math.BigDecimal;
@Entity @Table(name="store_packages")
public class StorePackage {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,length=120) private String name;
 @Column(nullable=false,length=1000) private String description;
 @Column(nullable=false,precision=12,scale=2) private BigDecimal price;
 @Column(nullable=false,length=3) private String currency;
 @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.LONG32VARCHAR)
 @Column(nullable=false) private String questionsJson;
 @Column(nullable=false) private int questionCount;
 @Column(length=120) private String course;
 @Column(length=120) private String topic;
 public String getCourse(){return course;} public String getTopic(){return topic;}
 public void tagTopic(String course,String topic){this.course=course;this.topic=topic;}
 protected StorePackage() {}
 public StorePackage(String name,String description,BigDecimal price,String currency,String json,int count) {
  this.name=name;this.description=description;this.price=price;this.currency=currency;this.questionsJson=json;this.questionCount=count;
 }
 public Long getId(){return id;} public String getName(){return name;} public String getDescription(){return description;}
 public BigDecimal getPrice(){return price;} public String getCurrency(){return currency;}
 public String getQuestionsJson(){return questionsJson;} public int getQuestionCount(){return questionCount;}
}
