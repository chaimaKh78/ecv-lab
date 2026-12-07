package com.ecvlab.post;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "posts")
public class Post {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long authorId;

    @Column(nullable = false, length = 50)
    private String authorName;

    @Column(nullable = false, length = 1000)
    private String content;

    private Instant createdAt = Instant.now();

    /** Ids of the users who liked this post (stored in table post_likes). */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "post_likes", joinColumns = @JoinColumn(name = "post_id"))
    @Column(name = "user_id")
    private Set<Long> likedBy = new HashSet<>();

    protected Post() {}

    public Post(Long authorId, String authorName, String content) {
        this.authorId = authorId;
        this.authorName = authorName;
        this.content = content;
    }

    public Long getId() { return id; }
    public Long getAuthorId() { return authorId; }
    public String getAuthorName() { return authorName; }
    public String getContent() { return content; }
    public Instant getCreatedAt() { return createdAt; }
    public Set<Long> getLikedBy() { return likedBy; }
    public void setContent(String content) { this.content = content; }
}
