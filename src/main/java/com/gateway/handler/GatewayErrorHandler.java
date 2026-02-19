package com.gateway.handler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GatewayErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        String path = exchange.getRequest().getPath().value();
        String method = exchange.getRequest().getMethod().name();
        String correlationId = exchange.getResponse().getHeaders().getFirst("X-Correlation-Id");

        log.error("Gateway error - path: {}, method: {}, correlationId: {}, error: {}", 
                path, method, correlationId, ex.getMessage(), ex);

        int status = HttpStatus.INTERNAL_SERVER_ERROR.value();
        String error = "Internal Server Error";
        String message = ex.getMessage();
        String gatewayError = "Gateway error";

        if (ex instanceof ResponseStatusException responseStatusException) {
            status = responseStatusException.getStatusCode().value();
            error = responseStatusException.getReason() != null 
                    ? responseStatusException.getReason() 
                    : HttpStatus.valueOf(status).getReasonPhrase();
            message = "No matching route found";
            gatewayError = "Route not found";
        } else if (ex.getCause() != null) {
            String causeMessage = ex.getCause().getMessage();
            if (causeMessage != null && causeMessage.contains("Connection refused")) {
                status = HttpStatus.BAD_GATEWAY.value();
                error = "Bad Gateway";
                message = "Downstream service unavailable";
                gatewayError = "Connection refused";
            } else if (causeMessage != null && causeMessage.contains("timeout")) {
                status = HttpStatus.GATEWAY_TIMEOUT.value();
                error = "Gateway Timeout";
                message = "Downstream service timed out";
                gatewayError = "Request timeout";
            } else {
                gatewayError = ex.getCause().getMessage();
            }
        }

        Map<String, Object> errorResponse = new LinkedHashMap<>();
        errorResponse.put("timestamp", Instant.now().toString());
        errorResponse.put("status", status);
        errorResponse.put("error", error);
        errorResponse.put("message", message);
        errorResponse.put("path", path);
        errorResponse.put("gatewayError", gatewayError);
        if (correlationId != null) {
            errorResponse.put("correlationId", correlationId);
        }

        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().setStatusCode(HttpStatus.valueOf(status));

        StringBuilder json = new StringBuilder();
        json.append("{");
        json.append("\"timestamp\":\"").append(errorResponse.get("timestamp")).append("\",");
        json.append("\"status\":").append(status).append(",");
        json.append("\"error\":\"").append(error).append("\",");
        json.append("\"message\":\"").append(escapeJson(message)).append("\",");
        json.append("\"path\":\"").append(path).append("\",");
        json.append("\"gatewayError\":\"").append(escapeJson(gatewayError)).append("\"");
        if (correlationId != null) {
            json.append(",\"correlationId\":\"").append(correlationId).append("\"");
        }
        json.append("}");

        return exchange.getResponse().writeWith(Mono.just(
                exchange.getResponse().bufferFactory().wrap(json.toString().getBytes())
        ));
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
