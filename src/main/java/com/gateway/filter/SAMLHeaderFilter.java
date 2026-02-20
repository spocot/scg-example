package com.gateway.filter;

import java.util.Map;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.gateway.config.GatewayProperties;
import com.gateway.util.JsonLogger;

@Component
public class SAMLHeaderFilter implements GlobalFilter, Ordered {

    private final GatewayProperties gatewayProperties;
    private final JsonLogger jsonLogger;

    public SAMLHeaderFilter(GatewayProperties gatewayProperties, JsonLogger jsonLogger) {
        this.gatewayProperties = gatewayProperties;
        this.jsonLogger = jsonLogger;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        String headerName = gatewayProperties.getSaml().getName();
        String headerValue = gatewayProperties.getSaml().getValue();

        jsonLogger.debug("Adding SAML header to request", Map.of("headerName", headerName, "path", path));

        HttpHeaders modifiedHeaders = new HttpHeaders();
        modifiedHeaders.putAll(exchange.getRequest().getHeaders());
        modifiedHeaders.set(headerName, headerValue);

        ServerWebExchange modifiedExchange = exchange.mutate()
                .request(builder -> builder.headers(headers -> {
                    headers.clear();
                    headers.putAll(modifiedHeaders);
                }))
                .build();

        return chain.filter(modifiedExchange);
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 1;
    }
}
