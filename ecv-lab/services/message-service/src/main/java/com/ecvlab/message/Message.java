package com.ecvlab.message;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "messages")
public class Message {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long fromUserId;

    @Column(nullable = false, length = 50)
    private String fromUsername;

    @Column(nullable = false)
    private Long toUserId;

    @Column(nullable = false, length = 1000)
    private String content;

    private Instant sentAt = Instant.now();

    protected Message() {}

    public Message(Long fromUserId, String fromUsername, Long toUserId, String content) {
        this.fromUserId = fromUserId;
        this.fromUsername = fromUsername;
        this.toUserId = toUserId;
        this.content = content;
    }

    public Long getId() { return id; }
    public Long getFromUserId() { return fromUserId; }
    public String getFromUsername() { return fromUsername; }
    public Long getToUserId() { return toUserId; }
    public String getContent() { return content; }
    public Instant getSentAt() { return sentAt; }
}
