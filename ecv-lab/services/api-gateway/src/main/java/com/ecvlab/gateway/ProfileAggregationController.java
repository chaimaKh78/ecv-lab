package com.ecvlab.gateway;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregation: one call from the frontend, two calls inside the cluster
 * (user-service + post-service), one combined answer.
 */
@RestController
public class ProfileAggregationController {

    private final RestTemplate restTemplate;

    public ProfileAggregationController(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @GetMapping("/api/profile/{userId}")
    public Map<String, Object> profile(@PathVariable Long userId, HttpServletRequest request) {
        HttpHeaders headers = new HttpHeaders();
        headers.set("X-User-Id", String.valueOf(request.getAttribute(AuthFilter.USER_ID)));
        headers.set("X-Username", String.valueOf(request.getAttribute(AuthFilter.USERNAME)));
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        Map<String, Object> user;
        try {
            user = restTemplate.exchange("http://user-service/api/users/" + userId, HttpMethod.GET, entity,
                    new ParameterizedTypeReference<Map<String, Object>>() {}).getBody();
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "user not found");
        }
        List<Map<String, Object>> posts = restTemplate.exchange("http://post-service/api/posts?authorId=" + userId,
                HttpMethod.GET, entity, new ParameterizedTypeReference<List<Map<String, Object>>>() {}).getBody();

        int totalLikes = posts.stream().mapToInt(p -> ((Number) p.get("likes")).intValue()).sum();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("user", user);
        result.put("postCount", posts.size());
        result.put("totalLikes", totalLikes);
        result.put("posts", posts);
        return result;
    }
}
