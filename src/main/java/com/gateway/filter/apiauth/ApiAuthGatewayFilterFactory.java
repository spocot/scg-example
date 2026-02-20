package com.gateway.filter.apiauth;

import java.util.List;
import java.util.Map;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebExchange.Builder;

import com.gateway.filter.apiauth.ApiAuthProperties.RouteAuthConfig;
import com.gateway.util.JsonLogger;

import lombok.Getter;
import lombok.NoArgsConstructor;
import reactor.core.publisher.Mono;

@Component
public class ApiAuthGatewayFilterFactory
        extends AbstractGatewayFilterFactory<ApiAuthGatewayFilterFactory.Config> {

    private final ApiAuthProperties properties;
    private final JsonLogger jsonLogger;

    public ApiAuthGatewayFilterFactory(ApiAuthProperties properties, JsonLogger jsonLogger) {
        super(Config.class);
        this.properties = properties;
        this.jsonLogger = jsonLogger;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return apply(config.getRouteKey());
    }

    public GatewayFilter apply(String routeKey) {
        RouteAuthConfig routeConfig = properties.getCredentials().get(routeKey);
        if (routeConfig == null) {
            throw new IllegalArgumentException("No ApiAuth configuration found for route: " + routeKey);
        }

        String clientIdHeader = routeConfig.getClientIdHeader() != null
                ? routeConfig.getClientIdHeader()
                : properties.getClientIdHeader();
        String clientSecretHeader = routeConfig.getClientSecretHeader() != null
                ? routeConfig.getClientSecretHeader()
                : properties.getClientSecretHeader();
        String clientId = routeConfig.getClientId();
        String clientSecret = routeConfig.getClientSecret();

        jsonLogger.debug("Adding API auth headers to route",
                Map.of("routeKey", routeKey, "clientIdHeader", clientIdHeader, "clientSecretHeader", clientSecretHeader));

        return (exchange, chain) -> {
            HttpHeaders modifiedHeaders = new HttpHeaders();
            modifiedHeaders.putAll(exchange.getRequest().getHeaders());
            modifiedHeaders.set(clientIdHeader, clientId);
            modifiedHeaders.set(clientSecretHeader, clientSecret);

            Builder mutatedExchangeBuilder = exchange.mutate();
            mutatedExchangeBuilder.request(builder -> builder.headers(headers -> {
                headers.clear();
                headers.putAll(modifiedHeaders);
            }));

            return chain.filter(mutatedExchangeBuilder.build());
        };
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("routeKey");
    }

    @NoArgsConstructor
    @Getter
    public static class Config {
        private String routeKey;

        public void setRouteKey(String routeKey) {
            this.routeKey = routeKey;
        }
    }
}
