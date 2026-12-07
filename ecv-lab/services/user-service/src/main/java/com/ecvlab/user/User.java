package com.ecvlab.user;

import jakarta.persistence.*;
import java.time.Instant;

/** A user profile. Login data (password) lives in the API Gateway, not here. */
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(nullable = false, length = 100)
    private String displayName;

    @Column(length = 500)
    private String bio = "";

    private Instant createdAt = Instant.now();

    protected User() {}

    public User(String username, String displayName) {
        this.username = username;
        this.displayName = displayName;
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getDisplayName() { return displayName; }
    public String getBio() { return bio; }
    public Instant getCreatedAt() { return createdAt; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public void setBio(String bio) { this.bio = bio; }
}
