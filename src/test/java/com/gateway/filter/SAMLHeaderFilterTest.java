package com.gateway.filter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Answers;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.ServerWebExchange.Builder;

import reactor.core.publisher.Mono;

import com.gateway.config.GatewayProperties;
import com.gateway.config.GatewayProperties.SAMLHeaderProperties;
import com.gateway.util.JsonLogger;

class SAMLHeaderFilterTest {

    private GatewayProperties gatewayProperties;
    private JsonLogger jsonLogger;
    private SAMLHeaderFilter filter;
    private ServerWebExchange exchange;
    private ServerHttpRequest request;
    private GatewayFilterChain chain;

    @BeforeEach
    void setUp() {
        gatewayProperties = new GatewayProperties();
        SAMLHeaderProperties saml = new SAMLHeaderProperties();
        saml.setName("Authorization");
        saml.setValue("test-saml-token");
        gatewayProperties.setSaml(saml);

        jsonLogger = mock(JsonLogger.class);

        filter = new SAMLHeaderFilter(gatewayProperties, jsonLogger);

        exchange = mock(ServerWebExchange.class);
        request = mock(ServerHttpRequest.class, Answers.RETURNS_DEEP_STUBS);
        chain = mock(GatewayFilterChain.class);

        Builder builder = mock(ServerWebExchange.Builder.class, Answers.RETURNS_MOCKS);
        when(exchange.mutate()).thenReturn(builder);
        when(builder.build()).thenReturn(exchange);

        when(exchange.getRequest()).thenReturn(request);
        when(chain.filter(any(ServerWebExchange.class))).thenReturn(Mono.empty());
    }

    @Test
    void shouldCallFilterChain() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Content-Type", "application/json");
        when(request.getHeaders()).thenReturn(headers);

        filter.filter(exchange, chain);

        verify(chain).filter(any(ServerWebExchange.class));
    }

    @Test
    void shouldHaveCorrectFilterOrder() {
        org.junit.jupiter.api.Assertions.assertEquals(
                Ordered.HIGHEST_PRECEDENCE + 1,
                filter.getOrder());
    }
}
