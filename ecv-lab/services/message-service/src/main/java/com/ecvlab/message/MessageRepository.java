package com.ecvlab.message;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {

    /** All messages between two users, oldest first. */
    @Query("select m from Message m where (m.fromUserId = :a and m.toUserId = :b) "
         + "or (m.fromUserId = :b and m.toUserId = :a) order by m.sentAt")
    List<Message> conversation(Long a, Long b);

    List<Message> findTop50ByToUserIdOrderBySentAtDesc(Long toUserId);
}
