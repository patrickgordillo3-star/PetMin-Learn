package com.petmin.learn.store;
import jakarta.validation.Valid;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.http.*;
import java.util.*;
@RestController
@RequestMapping("/api/v1")
public class StoreApiController {
 private final StoreService store;
 public StoreApiController(StoreService store){this.store=store;}
 @GetMapping("/public/catalog") public List<StoreModels.Pack> catalog(){return store.catalog();}
 @GetMapping("/mobile/packages") public List<StoreModels.Pack> owned(@AuthenticationPrincipal Jwt jwt){return store.owned(jwt.getSubject());}
 @GetMapping("/mobile/quiz") public List<StoreModels.Question> quiz(@AuthenticationPrincipal Jwt jwt){return store.quiz(jwt.getSubject());}
 @PostMapping("/store/orders") public StoreModels.Order checkout(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody StoreModels.Checkout request){return store.checkout(jwt.getSubject(),request);}
 @PostMapping("/store/orders/{id}/demo-confirm") public StoreModels.Order confirm(@AuthenticationPrincipal Jwt jwt,@PathVariable String id,@Valid @RequestBody StoreModels.Confirmation request){return store.confirm(jwt.getSubject(),id,request.approved());}
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<Map<String,String>> badInput(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
}