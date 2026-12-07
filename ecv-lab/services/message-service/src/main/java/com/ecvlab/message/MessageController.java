package com.ecvlab.message;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Direct messages between users. */
@RestController
@RequestMapping("/api/messages")
public class MessageController {

    record SendMessage(@NotNull Long toUserId, @NotBlank @Size(max = 1000) String content) {}

    private final MessageRepository messages;

    public MessageController(MessageRepository messages) {
        this.messages = messages;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Message send(@RequestHeader("X-User-Id") Long me, @RequestHeader("X-Username") String username,
                        @Valid @RequestBody SendMessage body) {
        if (body.toUserId().equals(me)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "you cannot message yourself");
        }
        return messages.save(new Message(me, username, body.toUserId(), body.content()));
    }

    /** The conversation between me and another user. */
    @GetMapping("/conversations/{otherUserId}")
    public List<Message> conversation(@RequestHeader("X-User-Id") Long me, @PathVariable Long otherUserId) {
        return messages.conversation(me, otherUserId);
    }

    /** The latest messages sent to me. */
    @GetMapping("/inbox")
    public List<Message> inbox(@RequestHeader("X-User-Id") Long me) {
        return messages.findTop50ByToUserIdOrderBySentAtDesc(me);
    }
}
