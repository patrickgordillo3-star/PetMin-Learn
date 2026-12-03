package com.petmin.learn.store;
import java.time.*;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.*;
import org.springframework.core.annotation.Order;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.core.*;
@Configuration @EnableWebSecurity
public class StoreSecurityConfig {
 @Bean JwtDecoder firebaseDecoder(@Value("${petmin.firebase.project-id:petmin-eb99b}") String project){
  var decoder=NimbusJwtDecoder.withJwkSetUri("https://www.googleapis.com/service_accounts/v1/jwk/securetoken@system.gserviceaccount.com").build();
  decoder.setJwtValidator(validators(project));
  return decoder;
 }
 public static OAuth2TokenValidator<Jwt> validators(String project){
  OAuth2TokenValidator<Jwt> claims=token->{
   Instant now=Instant.now().plusSeconds(60);
   boolean valid=List.of(project).equals(token.getAudience())&&token.getSubject()!=null&&!token.getSubject().isBlank()&&token.getSubject().length()<=128&&
    token.getIssuedAt()!=null&&!token.getIssuedAt().isAfter(now)&&token.getExpiresAt()!=null;
   Object auth=token.getClaims().get("auth_time");
   valid=valid&&auth instanceof Number&&((Number)auth).longValue()>=0&&((Number)auth).longValue()<=now.getEpochSecond();
   return valid?OAuth2TokenValidatorResult.success():OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token","Token de Firebase no válido.",null));
  };
  return new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer("https://securetoken.google.com/"+project),claims);
 }
 @Bean @Order(1) SecurityFilterChain api(HttpSecurity http)throws Exception{
  return http.securityMatcher("/api/**").csrf(c->c.disable()).sessionManagement(s->s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
   .authorizeHttpRequests(a->a.requestMatchers("/api/v1/public/**").permitAll().anyRequest().authenticated())
   .oauth2ResourceServer(o->o.jwt(j->{})).build();
 }
 @Bean @Order(2) @Profile("!server") SecurityFilterChain web(HttpSecurity http, Environment environment)throws Exception{
  // Docker's proxy can present a bridge address for a connection to the loopback-only host port.
  boolean dockerLocal = environment.matchesProfiles("docker-local");
  return http.authorizeHttpRequests(a->a.requestMatchers("/tienda","/shop/**","/css/**","/error").permitAll()
   .anyRequest().access((authentication,context)->new org.springframework.security.authorization.AuthorizationDecision(
    dockerLocal||"127.0.0.1".equals(context.getRequest().getRemoteAddr())||"::1".equals(context.getRequest().getRemoteAddr())||"0:0:0:0:0:0:0:1".equals(context.getRequest().getRemoteAddr()))))
   .build();
 }
}
