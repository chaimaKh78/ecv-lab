package com.ecvlab.gateway;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

/** Register / login / logout. Not under /api, so no token is needed to call these. */
@RestController
@RequestMapping("/auth")
public class AuthController {

    record RegisterRequest(@NotBlank @Size(min = 3, max = 50) @Pattern(regexp = "[a-zA-Z0-9_.-]+") String username,
                           @NotBlank @Size(min = 6, max = 100) String password,
                           @NotBlank @Size(max = 100) String displayName) {}
    record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    record UserProfile(Long id, String username, String displayName) {}
    record AuthResponse(String token, Long userId, String username) {}

    private final AccountRepository accounts;
    private final TokenService tokens;
    private final BCryptPasswordEncoder encoder;
    private final RestTemplate restTemplate;

    public AuthController(AccountRepository accounts, TokenService tokens,
                          BCryptPasswordEncoder encoder, RestTemplate restTemplate) {
        this.accounts = accounts;
        this.tokens = tokens;
        this.encoder = encoder;
        this.restTemplate = restTemplate;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest body) {
        if (accounts.existsByUsername(body.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "username already taken");
        }
        // service-to-service call: the gateway asks the user-service (found via Eureka) to create the profile
        UserProfile profile;
        try {
            profile = restTemplate.postForObject("http://user-service/api/users",
                    Map.of("username", body.username(), "displayName", body.displayName()), UserProfile.class);
        } catch (HttpClientErrorException.Conflict e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "username already taken");
        }
        Account account = accounts.save(new Account(body.username(), encoder.encode(body.password()), profile.id()));
        return new AuthResponse(tokens.issue(account), account.getUserId(), account.getUsername());
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest body) {
        Account account = accounts.findByUsername(body.username())
                .filter(a -> encoder.matches(body.password(), a.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "wrong username or password"));
        return new AuthResponse(tokens.issue(account), account.getUserId(), account.getUsername());
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@RequestHeader(value = "Authorization", required = false) String authorization) {
        tokens.revoke(authorization);
    }

    @GetMapping("/me")
    public AuthResponse me(@RequestHeader(value = "Authorization", required = false) String authorization) {
        Account account = tokens.resolve(authorization)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "not logged in"));
        return new AuthResponse(null, account.getUserId(), account.getUsername());
    }
}
