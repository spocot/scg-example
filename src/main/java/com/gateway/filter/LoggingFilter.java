package com.gateway.filter;

import java.util.Map;
import java.util.UUID;

import org.slf4j.MDC;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.http.HttpHeaders;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.gateway.config.GatewayProperties;
import com.gateway.util.JsonLogger;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private final GatewayProperties gatewayProperties;
    private final JsonLogger jsonLogger;

    public LoggingFilter(GatewayProperties gatewayProperties, JsonLogger jsonLogger) {
        this.gatewayProperties = gatewayProperties;
        this.jsonLogger = jsonLogger;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        if (!gatewayProperties.getLogging().isEnabled()) {
            return chain.filter(exchange);
        }

        String correlationId = UUID.randomUUID().toString();
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getPath().value();
        String method = request.getMethod().name();
        String remoteAddr = getRemoteAddress(request);
        long startTime = System.currentTimeMillis();

        GatewayProperties.MdcFields mdcFields = gatewayProperties.getLogging().getMdc();
        MDC.put(mdcFields.getCorrelationId(), correlationId);
        MDC.put(mdcFields.getPath(), path);
        MDC.put(mdcFields.getMethod(), method);

        String correlationHeader = gatewayProperties.getHeaders().getCorrelationId();
        jsonLogger.info("Request received", Map.of(
                mdcFields.getCorrelationId(), correlationId,
                mdcFields.getPath(), path,
                mdcFields.getMethod(), method,
                "remoteAddr", remoteAddr,
                "type", "request"
        ));

        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().add(correlationHeader, correlationId);

        return chain.filter(exchange).doOnTerminate(() -> {
            long duration = System.currentTimeMillis() - startTime;
            int statusCode = response.getStatusCode() != null
                    ? response.getStatusCode().value()
                    : 0;

            jsonLogger.info("Response sent", Map.of(
                    mdcFields.getCorrelationId(), correlationId,
                    mdcFields.getPath(), path,
                    mdcFields.getMethod(), method,
                    "statusCode", statusCode,
                    "duration", duration,
                    "type", "response"
            ));
            MDC.clear();
        }).onErrorResume(error -> {
            long duration = System.currentTimeMillis() - startTime;
            jsonLogger.error("Request failed", error, Map.of(
                    mdcFields.getCorrelationId(), correlationId,
                    mdcFields.getPath(), path,
                    mdcFields.getMethod(), method,
                    "duration", duration,
                    "type", "error"
            ));
            MDC.clear();
            return Mono.error(error);
        });
    }

    private String getRemoteAddress(ServerHttpRequest request) {
        String forwardedHeader = gatewayProperties.getHeaders().getForwardedFor();
        String forwarded = request.getHeaders().getFirst(forwardedHeader);
        if (forwarded != null && !forwarded.isEmpty()) {
            return forwarded.split(",")[0].trim();
        }
        if (request.getRemoteAddress() != null) {
            return request.getRemoteAddress().getAddress().getHostAddress();
        }
        return "unknown";
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 2;
    }
}
