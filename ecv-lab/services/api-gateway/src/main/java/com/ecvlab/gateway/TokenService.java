package com.ecvlab.gateway;

import org.springframework.stereotype.Service;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

@Service
public class TokenService {
    private static final Duration TOKEN_LIFETIME = Duration.ofHours(12);
    private final AuthTokenRepository tokens;

    public TokenService(AuthTokenRepository tokens) {
        this.tokens = tokens;
    }

    public String issue(Account account) {
        String token = UUID.randomUUID().toString().replace("-", "") + UUID.randomUUID().toString().replace("-", "");
        tokens.save(new AuthToken(token, account));
        return token;
    }

    /** "Bearer abc..." -> the account, if the token exists and has not expired. */
    public Optional<Account> resolve(String authorizationHeader) {
        if (authorizationHeader == null || !authorizationHeader.startsWith("Bearer ")) {
            return Optional.empty();
        }
        return tokens.findById(authorizationHeader.substring(7).trim())
                .filter(t -> t.getCreatedAt().plus(TOKEN_LIFETIME).isAfter(Instant.now()))
                .map(AuthToken::getAccount);
    }

    public void revoke(String authorizationHeader) {
        if (authorizationHeader != null && authorizationHeader.startsWith("Bearer ")) {
            tokens.deleteById(authorizationHeader.substring(7).trim());
        }
    }
}
