package com.petmin.learn.store;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
class FirebaseTokenValidationTest {
 private Jwt token(String project,String issuer,boolean auth){
  var now=Instant.now();var b=Jwt.withTokenValue("not-a-real-token").header("alg","RS256").subject("test-uid").audience(List.of(project))
   .issuer(issuer).issuedAt(now.minusSeconds(5)).expiresAt(now.plusSeconds(600));
  if(auth)b.claim("auth_time",now.minusSeconds(5).getEpochSecond());return b.build();
 }
 @Test void acceptsExpectedFirebaseClaims(){assertFalse(StoreSecurityConfig.validators("petmin-eb99b").validate(token("petmin-eb99b","https://securetoken.google.com/petmin-eb99b",true)).hasErrors());}
 @Test void rejectsDifferentProjects(){assertTrue(StoreSecurityConfig.validators("petmin-eb99b").validate(token("different-project","https://securetoken.google.com/petmin-eb99b",true)).hasErrors());}
 @Test void rejectsWrongIssuerOrMissingAuthenticationTime(){
  assertTrue(StoreSecurityConfig.validators("petmin-eb99b").validate(token("petmin-eb99b","https://invalid.example.test",true)).hasErrors());
  assertTrue(StoreSecurityConfig.validators("petmin-eb99b").validate(token("petmin-eb99b","https://securetoken.google.com/petmin-eb99b",false)).hasErrors());
 }
}