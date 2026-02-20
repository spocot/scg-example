package com.gateway.handler;

import java.net.URI;
import java.util.Map;

import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import com.gateway.config.GatewayProperties;
import com.gateway.util.JsonLogger;

@Component
@Order(-2)
public class GatewayErrorHandler implements ErrorWebExceptionHandler {

    private final GatewayProperties gatewayProperties;
    private final JsonLogger jsonLogger;

    public GatewayErrorHandler(GatewayProperties gatewayProperties, JsonLogger jsonLogger) {
        this.gatewayProperties = gatewayProperties;
        this.jsonLogger = jsonLogger;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        String path = exchange.getRequest().getPath().value();
        String method = exchange.getRequest().getMethod().name();
        String correlationIdHeader = gatewayProperties.getHeaders().getCorrelationId();
        String correlationId = exchange.getResponse().getHeaders().getFirst(correlationIdHeader);

        URI mappedUrl = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);

        jsonLogger.error("Gateway error",
                ex, Map.of(
                        "path", path,
                        "method", method,
                        "correlationId", correlationId != null ? correlationId : "",
                        "mappedUrl", mappedUrl != null ? mappedUrl.toString() : ""
                ));

        GatewayProperties.ErrorProperties errorProps = gatewayProperties.getError();

        int status = HttpStatus.INTERNAL_SERVER_ERROR.value();
        String error = errorProps.getInternalServerErrorMsg();
        String message = ex.getMessage();
        String gatewayError = errorProps.getGatewayErrorMsg();

        if (ex instanceof ResponseStatusException responseStatusException) {
            status = responseStatusException.getStatusCode().value();
            error = responseStatusException.getReason() != null
                    ? responseStatusException.getReason()
                    : HttpStatus.valueOf(status).getReasonPhrase();
            message = errorProps.getNoMatchingRouteMsg();
            gatewayError = errorProps.getRouteNotFoundMsg();
        } else if (ex.getCause() != null) {
            String causeMessage = ex.getCause().getMessage();
            if (causeMessage != null && causeMessage.contains(errorProps.getConnectionRefusedMsg())) {
                status = HttpStatus.BAD_GATEWAY.value();
                error = "Bad Gateway";
                message = errorProps.getDownstreamUnavailableMsg();
                gatewayError = errorProps.getConnectionRefusedMsg();
            } else if (causeMessage != null && causeMessage.contains(errorProps.getRequestTimeoutMsg())) {
                status = HttpStatus.GATEWAY_TIMEOUT.value();
                error = errorProps.getGatewayTimeoutMsg();
                message = errorProps.getDownstreamTimeoutMsg();
                gatewayError = errorProps.getRequestTimeoutMsg();
            } else {
                gatewayError = ex.getCause().getMessage();
            }
        }

        ErrorResponse errorResponse = new ErrorResponse();
        errorResponse.setTimestamp(java.time.Instant.now().toString());
        errorResponse.setStatus(status);
        errorResponse.setError(error);
        errorResponse.setMessage(message);
        errorResponse.setPath(path);
        if (mappedUrl != null) {
            errorResponse.setMappedUrl(mappedUrl.toString());
        }
        errorResponse.setGatewayError(gatewayError);
        if (correlationId != null) {
            errorResponse.setCorrelationId(correlationId);
        }

        exchange.getResponse().getHeaders().setContentType(MediaType.APPLICATION_JSON);
        exchange.getResponse().setStatusCode(HttpStatus.valueOf(status));

        return exchange.getResponse().writeWith(Mono.just(
                exchange.getResponse().bufferFactory().wrap(errorResponse.toJson().getBytes())
        ));
    }

    public static class ErrorResponse {
        private String timestamp;
        private int status;
        private String error;
        private String message;
        private String path;
        private String mappedUrl;
        private String gatewayError;
        private String correlationId;

        public String getTimestamp() { return timestamp; }
        public void setTimestamp(String timestamp) { this.timestamp = timestamp; }
        public int getStatus() { return status; }
        public void setStatus(int status) { this.status = status; }
        public String getError() { return error; }
        public void setError(String error) { this.error = error; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getPath() { return path; }
        public void setPath(String path) { this.path = path; }
        public String getMappedUrl() { return mappedUrl; }
        public void setMappedUrl(String mappedUrl) { this.mappedUrl = mappedUrl; }
        public String getGatewayError() { return gatewayError; }
        public void setGatewayError(String gatewayError) { this.gatewayError = gatewayError; }
        public String getCorrelationId() { return correlationId; }
        public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

        public String toJson() {
            StringBuilder sb = new StringBuilder("{");
            sb.append("\"timestamp\":\"").append(timestamp).append("\",");
            sb.append("\"status\":").append(status).append(",");
            sb.append("\"error\":\"").append(error).append("\",");
            sb.append("\"message\":\"").append(escape(message)).append("\",");
            sb.append("\"path\":\"").append(path).append("\"");
            if (mappedUrl != null) {
                sb.append(",\"mappedUrl\":\"").append(mappedUrl).append("\"");
            }
            if (gatewayError != null) {
                sb.append(",\"gatewayError\":\"").append(escape(gatewayError)).append("\"");
            }
            if (correlationId != null) {
                sb.append(",\"correlationId\":\"").append(correlationId).append("\"");
            }
            sb.append("}");
            return sb.toString();
        }

        private String escape(String s) {
            if (s == null) return "";
            return s.replace("\\", "\\\\").replace("\"", "\\\"");
        }
    }
}
