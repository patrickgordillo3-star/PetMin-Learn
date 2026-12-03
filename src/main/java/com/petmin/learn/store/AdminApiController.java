package com.petmin.learn.store;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.List;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/admin")
class AdminApiController {
    private final AuthenticationManager authenticationManager;
    private final AdminJwt tokens;
    private final StoreService store;

    AdminApiController(AuthenticationConfiguration authentication, AdminJwt tokens, StoreService store) throws Exception {
        this.authenticationManager = authentication.getAuthenticationManager();
        this.tokens = tokens;
        this.store = store;
    }

    record Credentials(@NotBlank @Size(max = 40) String username, @NotBlank @Size(max = 72) String password) {}
    record AccessToken(String accessToken, String tokenType, long expiresIn) {}
    record AdminProfile(String username, String role) {}

    @PostMapping(value = "/auth/token", consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<AccessToken> login(@Valid @RequestBody Credentials credentials) {
        try {
            if (credentials.password().getBytes(StandardCharsets.UTF_8).length > 72) {
                throw new BadCredentialsException("Credenciales inválidas.");
            }
            var user = authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(credentials.username(), credentials.password()));
            if (user.getAuthorities().stream().noneMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"))) {
                throw new BadCredentialsException("Credenciales inválidas.");
            }
            return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                    .body(new AccessToken(tokens.issue(user.getName()), "Bearer", AdminJwt.LIFETIME.toSeconds()));
        } catch (AuthenticationException invalid) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales administrativas inválidas.");
        }
    }

    @GetMapping("/me")
    AdminProfile profile(Principal user) {
        return new AdminProfile(user.getName(), "ADMIN");
    }

    @GetMapping("/paquetes")
    List<StoreModels.Pack> packages() {
        return store.catalog();
    }
}
