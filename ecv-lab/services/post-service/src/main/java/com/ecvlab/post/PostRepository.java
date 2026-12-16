package com.ecvlab.post;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {
    List<Post> findAllByOrderByCreatedAtDesc(Pageable pageable);   // one page, newest first (SQL LIMIT/OFFSET)
    List<Post> findByAuthorIdOrderByCreatedAtDesc(Long authorId);
}
