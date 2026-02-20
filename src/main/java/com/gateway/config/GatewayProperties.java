package com.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Validated
@Data
@NoArgsConstructor
@AllArgsConstructor
@ConfigurationProperties(prefix = "gateway")
public class GatewayProperties {

    @Valid
    private SAMLHeaderProperties saml = new SAMLHeaderProperties();

    @Valid
    private TimeoutProperties timeout = new TimeoutProperties();

    @Valid
    private LoggingProperties logging = new LoggingProperties();

    @Valid
    private HeaderProperties headers = new HeaderProperties();

    @Valid
    private ErrorProperties error = new ErrorProperties();

    @Valid
    private SSLProperties ssl = new SSLProperties();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SAMLHeaderProperties {

        @NotBlank
        private String name = "Authorization";

        @NotBlank
        private String value = "placeholder-saml-assertion";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TimeoutProperties {

        @NotNull
        private Long read = 60000L;

        @NotNull
        private Long connect = 60000L;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LoggingProperties {

        private boolean enabled = true;

        private boolean logRequestBody = false;

        private boolean logResponseBody = false;

        private MdcFields mdc = new MdcFields();

        private LogFields fields = new LogFields();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MdcFields {

        private String correlationId = "correlationId";
        private String path = "path";
        private String method = "method";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LogFields {

        private String timestamp = "timestamp";
        private String level = "level";
        private String message = "message";
        private String loggerName = "loggerName";
        private String threadName = "threadName";
        private String errorMessage = "errorMessage";
        private String errorKind = "errorKind";
        private String extra = "extra";

        private String correlationId = "correlationId";
        private String path = "path";
        private String method = "method";
        private String remoteAddr = "remoteAddr";
        private String statusCode = "statusCode";
        private String durationMs = "duration_ms";
        private String type = "type";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class HeaderProperties {

        @NotBlank
        private String correlationId = "X-Correlation-Id";

        @NotBlank
        private String forwardedFor = "X-Forwarded-For";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ErrorProperties {

        private String internalServerErrorMsg = "Internal Server Error";
        private String gatewayErrorMsg = "Gateway error";
        private String noMatchingRouteMsg = "No matching route found";
        private String routeNotFoundMsg = "Route not found";
        private String connectionRefusedMsg = "Connection refused";
        private String downstreamUnavailableMsg = "Downstream service unavailable";
        private String requestTimeoutMsg = "timeout";
        private String gatewayTimeoutMsg = "Gateway Timeout";
        private String downstreamTimeoutMsg = "Downstream service timed out";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SSLProperties {

        private boolean enabled = false;
        private String trustStore = "";
        private String trustStorePassword = "";
        private String trustStoreType = "JKS";
    }
}
