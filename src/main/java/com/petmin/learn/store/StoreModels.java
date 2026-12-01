package com.petmin.learn.store;
import java.math.BigDecimal;
import java.util.*;
import jakarta.validation.constraints.*;
public final class StoreModels {
 private StoreModels(){}
 public record Question(long id,String topic,String prompt,List<String> options,int correctAnswer,String explanation){}
 public record Pack(Long id,String name,String description,BigDecimal price,String currency,int questionCount,String mode){}
 public record Order(String id,Long packageId,String status,String mode,BigDecimal amount,String currency){}
 public record Checkout(@NotNull Long packageId,@NotNull UUID requestId){}
 public record Confirmation(@NotNull Boolean approved){}
 public static Pack pack(StorePackage p){return new Pack(p.getId(),p.getName(),p.getDescription(),p.getPrice(),p.getCurrency(),p.getQuestionCount(),"DEMO");}
 public static Order order(PurchaseOrder o){return new Order(o.getId(),o.getPack().getId(),o.getStatus(),o.getMode(),o.getAmount(),o.getCurrency());}
}