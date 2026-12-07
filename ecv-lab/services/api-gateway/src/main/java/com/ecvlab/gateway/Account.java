package com.ecvlab.gateway;

import jakarta.persistence.*;

/** Login data. Stored in the gateway's own database (gatewaydb), separate from user profiles. */
@Entity
@Table(name = "accounts")
public class Account {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false)
    private String passwordHash;

    /** Id of the matching profile in the user-service. */
    @Column(nullable = false)
    private Long userId;

    protected Account() {}

    public Account(String username, String passwordHash, Long userId) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.userId = userId;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Long getUserId() { return userId; }
}
