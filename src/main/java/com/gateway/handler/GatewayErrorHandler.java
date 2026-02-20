package com.gateway.handler;

import java.time.Instant;
import java.net.URI;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.web.reactive.error.ErrorWebExceptionHandler;
import org.springframework.cloud.gateway.support.ServerWebExchangeUtils;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.config.GatewayProperties;
import lombok.Data;
import reactor.core.publisher.Mono;

@Component
@Order(-2)
public class GatewayErrorHandler implements ErrorWebExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GatewayErrorHandler.class);

    private final ObjectMapper objectMapper;
    private final GatewayProperties gatewayProperties;

    public GatewayErrorHandler(ObjectMapper objectMapper, GatewayProperties gatewayProperties) {
        this.objectMapper = objectMapper;
        this.gatewayProperties = gatewayProperties;
    }

    @Override
    public Mono<Void> handle(ServerWebExchange exchange, Throwable ex) {
        String path = exchange.getRequest().getPath().value();
        String method = exchange.getRequest().getMethod().name();
        String correlationIdHeader = gatewayProperties.getHeaders().getCorrelationId();
        String correlationId = exchange.getResponse().getHeaders().getFirst(correlationIdHeader);

        URI mappedUrl = exchange.getAttribute(ServerWebExchangeUtils.GATEWAY_REQUEST_URL_ATTR);

        log.error("Gateway error - path: {}, method: {}, correlationId: {}, mappedUrl: {}, error: {}",
                path, method, correlationId, mappedUrl, ex.getMessage(), ex);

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
        errorResponse.setTimestamp(Instant.now().toString());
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

        String json;
        try {
            json = objectMapper.writeValueAsString(errorResponse);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize error response", e);
            json = "{}";
        }

        return exchange.getResponse().writeWith(Mono.just(
                exchange.getResponse().bufferFactory().wrap(json.getBytes())
        ));
    }

    @Data
    public static class ErrorResponse {
        private String timestamp;
        private int status;
        private String error;
        private String message;
        private String path;
        private String mappedUrl;
        private String gatewayError;
        private String correlationId;
    }
}
