package com.ecvlab.post;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

/** Posts and likes. The caller's identity comes from the gateway (X-User-Id, X-Username). */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    record PostBody(@NotBlank @Size(max = 1000) String content) {}
    record PostView(Long id, Long authorId, String authorName, String content,
                    Instant createdAt, int likes, boolean likedByMe) {
        static PostView of(Post p, Long me) {
            return new PostView(p.getId(), p.getAuthorId(), p.getAuthorName(), p.getContent(),
                    p.getCreatedAt(), p.getLikedBy().size(), me != null && p.getLikedBy().contains(me));
        }
    }

    private final PostRepository posts;

    public PostController(PostRepository posts) {
        this.posts = posts;
    }

    @GetMapping
    public List<PostView> list(@RequestParam(required = false) Long authorId,
                               @RequestParam(defaultValue = "0") int page,    // which page (0 = newest)
                               @RequestParam(defaultValue = "20") int size,   // posts per page
                               @RequestHeader(value = "X-User-Id", required = false) Long me) {
        // feed: one page only, never more than 100 posts (was: ALL posts -> P95 28 s in the k6 test)
        // profile (authorId): still all posts of that user, the gateway counts them for postCount
        List<Post> found = authorId == null
                ? posts.findAllByOrderByCreatedAtDesc(
                        PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 100)))
                : posts.findByAuthorIdOrderByCreatedAtDesc(authorId);
        return found.stream().map(p -> PostView.of(p, me)).toList();
    }

    @GetMapping("/{id}")
    public PostView get(@PathVariable Long id, @RequestHeader(value = "X-User-Id", required = false) Long me) {
        return PostView.of(find(id), me);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PostView create(@RequestHeader("X-User-Id") Long me, @RequestHeader("X-Username") String username,
                           @Valid @RequestBody PostBody body) {
        return PostView.of(posts.save(new Post(me, username, body.content())), me);
    }

    @PutMapping("/{id}")
    public PostView update(@PathVariable Long id, @RequestHeader("X-User-Id") Long me, @Valid @RequestBody PostBody body) {
        Post post = ownPost(id, me);
        post.setContent(body.content());
        return PostView.of(posts.save(post), me);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @RequestHeader("X-User-Id") Long me) {
        posts.delete(ownPost(id, me));
    }

    /** Like / unlike (toggle). */
    @PostMapping("/{id}/like")
    @Transactional
    public PostView toggleLike(@PathVariable Long id, @RequestHeader("X-User-Id") Long me) {
        Post post = find(id);
        if (!post.getLikedBy().remove(me)) {
            post.getLikedBy().add(me);
        }
        return PostView.of(posts.save(post), me);
    }

    private Post find(Long id) {
        return posts.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "post not found"));
    }

    private Post ownPost(Long id, Long me) {
        Post post = find(id);
        if (!post.getAuthorId().equals(me)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "you can only change your own posts");
        }
        return post;
    }
}
