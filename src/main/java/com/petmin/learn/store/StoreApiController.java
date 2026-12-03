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
 @GetMapping("/public/catalog/{id}") public StoreService.PackDetail detail(@PathVariable Long id){return store.publicDetail(id);}
 @GetMapping("/public/catalog") public List<StoreModels.Pack> catalog(){return store.publicCatalog();}
 @GetMapping("/mobile/packages") public List<StoreModels.Pack> owned(@AuthenticationPrincipal Jwt jwt){return store.owned(jwt.getSubject());}
 @PostMapping("/store/orders") public StoreModels.Order checkout(@AuthenticationPrincipal Jwt jwt,@Valid @RequestBody StoreModels.Checkout request){return store.checkoutPublished(jwt.getSubject(),request);}
 @GetMapping("/store/orders") public List<StoreModels.Order> orders(@AuthenticationPrincipal Jwt jwt){return store.demoOrders(jwt.getSubject());}
 @PostMapping("/store/orders/{id}/demo-confirm") public ResponseEntity<Void> customerConfirmationDisabled(){return ResponseEntity.status(HttpStatus.FORBIDDEN).build();}
 @ExceptionHandler(IllegalArgumentException.class) public ResponseEntity<Map<String,String>> badInput(IllegalArgumentException e){return ResponseEntity.badRequest().body(Map.of("message",e.getMessage()));}
}
