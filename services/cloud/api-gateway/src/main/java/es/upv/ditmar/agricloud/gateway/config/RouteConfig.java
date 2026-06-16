package es.upv.ditmar.agricloud.gateway.config;

import es.upv.ditmar.agricloud.gateway.filter.JwtAuthFilterFunction;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.RouterFunctions;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration
public class RouteConfig {

    @Value("${AUTH_SERVICE_HOST:localhost}")
    private String authServiceHost;

    @Value("${FARM_SERVICE_HOST:localhost}")
    private String farmServiceHost;

    @Value("${DEVICE_SERVICE_HOST:localhost}")
    private String deviceServiceHost;

    @Value("${TELEMETRY_SERVICE_HOST:localhost}")
    private String telemetryServiceHost;

    @Value("${ALERT_SERVICE_HOST:localhost}")
    private String alertServiceHost;

    @Value("${AI_MODEL_SERVICE_HOST:localhost}")
    private String aiModelServiceHost;

    private final JwtAuthFilterFunction jwtAuthFilterFunction;

    public RouteConfig(JwtAuthFilterFunction jwtAuthFilterFunction) {
        this.jwtAuthFilterFunction = jwtAuthFilterFunction;
    }

    @Bean
    public RouterFunction<ServerResponse> authServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/auth/**"),
                        HandlerFunctions.http("http://" + authServiceHost + ":8081"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> farmServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/farms/**"),
                        HandlerFunctions.http("http://" + farmServiceHost + ":8082"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> deviceServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/devices/**"),
                        HandlerFunctions.http("http://" + deviceServiceHost + ":8083"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> telemetryServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/telemetry/**"),
                        HandlerFunctions.http("http://" + telemetryServiceHost + ":8084"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> alertServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/alerts/**"),
                        HandlerFunctions.http("http://" + alertServiceHost + ":8085"))
                .filter(jwtAuthFilterFunction)
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> aiModelServiceRoute() {
        return RouterFunctions.route()
                .route(RequestPredicates.path("/api/models/**"),
                        HandlerFunctions.http("http://" + aiModelServiceHost + ":8086"))
                .filter(jwtAuthFilterFunction)
                .build();
    }
}