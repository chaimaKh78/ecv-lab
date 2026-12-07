package com.ecvlab.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerRequest;
import org.springframework.web.servlet.function.ServerResponse;

import java.util.function.Function;

import static org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions.lb;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

/**
 * Routing: /api/users/** -> user-service, /api/posts/** -> post-service, ...
 * lb("user-service") asks Eureka for a running instance of that service
 * (load balancing when there are several replicas).
 */
@Configuration
public class GatewayRoutes {

    @Bean
    RouterFunction<ServerResponse> userRoute() {
        return service("user-service", "/api/users/**");
    }

    @Bean
    RouterFunction<ServerResponse> postRoute() {
        return service("post-service", "/api/posts/**");
    }

    @Bean
    RouterFunction<ServerResponse> messageRoute() {
        return service("message-service", "/api/messages/**");
    }

    private static RouterFunction<ServerResponse> service(String serviceName, String pathPattern) {
        return route(serviceName)
                .route(path(pathPattern), http())
                .before(addIdentityHeaders())
                .filter(lb(serviceName))
                .build();
    }

    /** Pass the authenticated user to the microservice; never trust these headers from the client. */
    private static Function<ServerRequest, ServerRequest> addIdentityHeaders() {
        return request -> {
            Object userId = request.attribute(AuthFilter.USER_ID).orElse(null);
            Object username = request.attribute(AuthFilter.USERNAME).orElse(null);
            return ServerRequest.from(request).headers(h -> {
                h.remove("X-User-Id");
                h.remove("X-Username");
                if (userId != null) {
                    h.set("X-User-Id", userId.toString());
                    h.set("X-Username", username.toString());
                }
            }).build();
        };
    }
}
