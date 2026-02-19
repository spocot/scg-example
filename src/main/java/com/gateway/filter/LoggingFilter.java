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
import org.springframework.http.HttpMethod;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.gateway.config.GatewayProperties;
import com.gateway.filter.LoggingFilter.JsonLogEntry;

@Component
public class LoggingFilter implements GlobalFilter, Ordered {

    private static final Logger log = LoggerFactory.getLogger(LoggingFilter.class);

    private final GatewayProperties gatewayProperties;

    public LoggingFilter(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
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

        MDC.put("correlationId", correlationId);
        MDC.put("path", path);
        MDC.put("method", method);

        logRequest(correlationId, path, method, remoteAddr, request.getHeaders());

        ServerHttpResponse response = exchange.getResponse();
        response.getHeaders().add("X-Correlation-Id", correlationId);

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
        JsonLogEntry logEntry = new JsonLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel("INFO");
        logEntry.setMessage("Request received");
        logEntry.setLoggerName("com.gateway.filter.LoggingFilter");
        logEntry.setThreadName(Thread.currentThread().getName());

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("correlationId", correlationId);
        extra.put("path", path);
        extra.put("method", method);
        extra.put("remoteAddr", remoteAddr);
        extra.put("type", "request");
        logEntry.setExtra(extra);

        log.info("{}", logEntry.toJson());
    }

    private void logResponse(String correlationId, String path, String method, 
            int statusCode, long duration) {
        JsonLogEntry logEntry = new JsonLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel("INFO");
        logEntry.setMessage("Response sent");
        logEntry.setLoggerName("com.gateway.filter.LoggingFilter");
        logEntry.setThreadName(Thread.currentThread().getName());

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("correlationId", correlationId);
        extra.put("path", path);
        extra.put("method", method);
        extra.put("statusCode", statusCode);
        extra.put("duration_ms", duration);
        extra.put("type", "response");
        logEntry.setExtra(extra);

        log.info("{}", logEntry.toJson());
    }

    private void logError(String correlationId, String path, String method, 
            String errorMessage, long duration) {
        JsonLogEntry logEntry = new JsonLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel("ERROR");
        logEntry.setMessage("Request failed");
        logEntry.setLoggerName("com.gateway.filter.LoggingFilter");
        logEntry.setThreadName(Thread.currentThread().getName());
        logEntry.setErrorMessage(errorMessage);
        logEntry.setErrorKind("Exception");

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("correlationId", correlationId);
        extra.put("path", path);
        extra.put("method", method);
        extra.put("duration_ms", duration);
        extra.put("type", "error");
        logEntry.setExtra(extra);

        log.error("{}", logEntry.toJson());
    }

    private String getRemoteAddress(ServerHttpRequest request) {
        String forwarded = request.getHeaders().getFirst("X-Forwarded-For");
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

    static class JsonLogEntry {
        private String timestamp;
        private String level;
        private String message;
        private String loggerName;
        private String threadName;
        private String errorMessage;
        private String errorKind;
        private Map<String, Object> extra;

        public String getTimestamp() {
            return timestamp;
        }

        public void setTimestamp(String timestamp) {
            this.timestamp = timestamp;
        }

        public String getLevel() {
            return level;
        }

        public void setLevel(String level) {
            this.level = level;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

        public String getLoggerName() {
            return loggerName;
        }

        public void setLoggerName(String loggerName) {
            this.loggerName = loggerName;
        }

        public String getThreadName() {
            return threadName;
        }

        public void setThreadName(String threadName) {
            this.threadName = threadName;
        }

        public String getErrorMessage() {
            return errorMessage;
        }

        public void setErrorMessage(String errorMessage) {
            this.errorMessage = errorMessage;
        }

        public String getErrorKind() {
            return errorKind;
        }

        public void setErrorKind(String errorKind) {
            this.errorKind = errorKind;
        }

        public Map<String, Object> getExtra() {
            return extra;
        }

        public void setExtra(Map<String, Object> extra) {
            this.extra = extra;
        }

        public String toJson() {
            StringBuilder sb = new StringBuilder();
            sb.append("{");
            sb.append("\"timestamp\":\"").append(timestamp).append("\",");
            sb.append("\"level\":\"").append(level).append("\",");
            sb.append("\"message\":\"").append(escapeJson(message)).append("\",");
            sb.append("\"logger_name\":\"").append(loggerName).append("\",");
            sb.append("\"thread_name\":\"").append(threadName).append("\",");

            if (errorMessage != null) {
                sb.append("\"error\":{");
                sb.append("\"message\":\"").append(escapeJson(errorMessage)).append("\",");
                sb.append("\"kind\":\"").append(errorKind).append("\"");
                sb.append("},");
            }

            sb.append("\"dd\":{");
            sb.append("\"trace_id\":\"\",\"span_id\":\"\"");
            sb.append("},");

            sb.append("\"extra\":{");
            if (extra != null) {
                int count = 0;
                for (Map.Entry<String, Object> entry : extra.entrySet()) {
                    if (count > 0) {
                        sb.append(",");
                    }
                    sb.append("\"").append(entry.getKey()).append("\":\"")
                      .append(escapeJson(String.valueOf(entry.getValue()))).append("\"");
                    count++;
                }
            }
            sb.append("}");
            sb.append("}");
            return sb.toString();
        }

        private String escapeJson(String value) {
            if (value == null) {
                return "";
            }
            return value.replace("\\", "\\\\")
                        .replace("\"", "\\\"")
                        .replace("\n", "\\n")
                        .replace("\r", "\\r")
                        .replace("\t", "\\t");
        }
    }
}
