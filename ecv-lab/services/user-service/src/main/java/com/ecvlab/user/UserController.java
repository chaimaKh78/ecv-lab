package com.ecvlab.user;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * User profiles. The API Gateway authenticates the caller and passes its id
 * in the X-User-Id header, so this service never sees passwords or tokens.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    record CreateUser(@NotBlank @Size(max = 50) String username, @NotBlank @Size(max = 100) String displayName) {}
    record UpdateUser(@NotBlank @Size(max = 100) String displayName, @Size(max = 500) String bio) {}

    private final UserRepository users;

    public UserController(UserRepository users) {
        this.users = users;
    }

    @GetMapping
    public List<User> list() {
        return users.findAll();
    }

    @GetMapping("/{id}")
    public User get(@PathVariable Long id) {
        return users.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found"));
    }

    /** Called by the API Gateway when someone registers. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public User create(@Valid @RequestBody CreateUser body) {
        if (users.existsByUsername(body.username())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "username already taken");
        }
        return users.save(new User(body.username(), body.displayName()));
    }

    /** The logged-in user updates their own profile. */
    @PutMapping("/me")
    public User updateMe(@RequestHeader("X-User-Id") Long userId, @Valid @RequestBody UpdateUser body) {
        User user = get(userId);
        user.setDisplayName(body.displayName());
        user.setBio(body.bio() == null ? "" : body.bio());
        return users.save(user);
    }
}
