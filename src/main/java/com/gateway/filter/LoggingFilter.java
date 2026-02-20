package com.gateway.filter;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.config.GatewayProperties;
import lombok.Data;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);

    private final GatewayProperties gatewayProperties;
    private final ObjectMapper objectMapper;

    public LoggingFilter(GatewayProperties gatewayProperties, ObjectMapper objectMapper) {
        this.gatewayProperties = gatewayProperties;
        this.objectMapper = objectMapper;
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
        logRequest(correlationId, path, method, remoteAddr, request.getHeaders());

        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().add(correlationHeader, correlationId);

        return chain.filter(exchange).doOnTerminate(() -> {
            long duration = System.currentTimeMillis() - startTime;
            int statusCode = response.getStatusCode() != null
                    ? response.getStatusCode().value()
                    : 0;

            logResponse(correlationId, path, method, statusCode, duration);
            MDC.clear();
        }).onErrorResume(error -> {
            long duration = System.currentTimeMillis() - startTime;
            logError(correlationId, path, method, error.getMessage(), duration);
            MDC.clear();
            return Mono.error(error);
        });
    }

    private void logRequest(String correlationId, String path, String method,
            String remoteAddr, HttpHeaders headers) {
        GatewayProperties.LoggingProperties logging = gatewayProperties.getLogging();
        GatewayProperties.LogFields fields = logging.getFields();

        JsonLogEntry logEntry = new JsonLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel("INFO");
        logEntry.setMessage("Request received");
        logEntry.setLoggerName(LoggingFilter.class.getName());
        logEntry.setThreadName(Thread.currentThread().getName());

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put(fields.getCorrelationId(), correlationId);
        extra.put(fields.getPath(), path);
        extra.put(fields.getMethod(), method);
        extra.put(fields.getRemoteAddr(), remoteAddr);
        extra.put(fields.getType(), "request");
        logEntry.setExtra(extra);

        log.info("{}", toJson(logEntry));
    }

    private void logResponse(String correlationId, String path, String method,
            int statusCode, long duration) {
        GatewayProperties.LoggingProperties logging = gatewayProperties.getLogging();
        GatewayProperties.LogFields fields = logging.getFields();

        JsonLogEntry logEntry = new JsonLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel("INFO");
        logEntry.setMessage("Response sent");
        logEntry.setLoggerName(LoggingFilter.class.getName());
        logEntry.setThreadName(Thread.currentThread().getName());

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put(fields.getCorrelationId(), correlationId);
        extra.put(fields.getPath(), path);
        extra.put(fields.getMethod(), method);
        extra.put(fields.getStatusCode(), statusCode);
        extra.put(fields.getDurationMs(), duration);
        extra.put(fields.getType(), "response");
        logEntry.setExtra(extra);

        log.info("{}", toJson(logEntry));
    }

    private void logError(String correlationId, String path, String method,
            String errorMessage, long duration) {
        GatewayProperties.LoggingProperties logging = gatewayProperties.getLogging();
        GatewayProperties.LogFields fields = logging.getFields();

        JsonLogEntry logEntry = new JsonLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel("ERROR");
        logEntry.setMessage("Request failed");
        logEntry.setLoggerName(LoggingFilter.class.getName());
        logEntry.setThreadName(Thread.currentThread().getName());
        logEntry.setErrorMessage(errorMessage);
        logEntry.setErrorKind("Exception");

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put(fields.getCorrelationId(), correlationId);
        extra.put(fields.getPath(), path);
        extra.put(fields.getMethod(), method);
        extra.put(fields.getDurationMs(), duration);
        extra.put(fields.getType(), "error");
        logEntry.setExtra(extra);

        log.error("{}", toJson(logEntry));
    }

    private String toJson(JsonLogEntry logEntry) {
        try {
            return objectMapper.writeValueAsString(logEntry);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize log entry", e);
            return "{}";
        }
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

    @Data
    static class JsonLogEntry {
        private String timestamp;
        private String level;
        private String message;
        private String loggerName;
        private String threadName;
        private String errorMessage;
        private String errorKind;
        private Map<String, Object> extra;
    }
}
