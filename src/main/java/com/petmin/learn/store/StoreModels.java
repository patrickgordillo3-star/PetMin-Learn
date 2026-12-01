package com.petmin.learn.store;
import java.math.BigDecimal;
import java.util.*;
import jakarta.validation.constraints.*;
public final class StoreModels {
 private StoreModels(){}
 public record Question(long id,String topic,String prompt,List<String> options,int correctAnswer,String explanation,String course,String subtopic){
  public Question(long id,String topic,String prompt,List<String> options,int correctAnswer,String explanation){this(id,topic,prompt,options,correctAnswer,explanation,null,null);}
 }
 public record Pack(Long id,String name,String description,BigDecimal price,String currency,int questionCount,String mode,String course,String topic){}
 public record Order(String id,Long packageId,String status,String mode,BigDecimal amount,String currency){}
 public record Checkout(@NotNull Long packageId,@NotNull UUID requestId){}
 public record Confirmation(@NotNull Boolean approved){}
 public static Pack pack(StorePackage p){return new Pack(p.getId(),p.getName(),p.getDescription(),p.getPrice(),p.getCurrency(),p.getQuestionCount(),"DEMO",p.getCourse(),p.getTopic());}
 public static Order order(PurchaseOrder o){return new Order(o.getId(),o.getPack().getId(),o.getStatus(),o.getMode(),o.getAmount(),o.getCurrency());}
}