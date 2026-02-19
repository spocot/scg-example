package com.gateway.filter;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.gateway.config.GatewayProperties;

@Component
public class SAMLHeaderFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(SAMLHeaderFilter.class);

    private final GatewayProperties gatewayProperties;

    public SAMLHeaderFilter(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        String path = exchange.getRequest().getPath().value();
        String headerName = gatewayProperties.getSaml().getName();
        String headerValue = gatewayProperties.getSaml().getValue();

        log.debug("Adding SAML header: {} to request: {}", headerName, path);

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
