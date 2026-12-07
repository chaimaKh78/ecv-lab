package com.ecvlab.gateway;

import jakarta.persistence.*;
import java.time.Instant;

/** A login session: a random token given to the client after login. */
@Entity
@Table(name = "auth_tokens")
public class AuthToken {
    @Id
    @Column(length = 64)
    private String token;

    @ManyToOne(optional = false, fetch = FetchType.EAGER)
    private Account account;

    private Instant createdAt = Instant.now();

    protected AuthToken() {}

    public AuthToken(String token, Account account) {
        this.token = token;
        this.account = account;
    }

    public String getToken() { return token; }
    public Account getAccount() { return account; }
    public Instant getCreatedAt() { return createdAt; }
}
