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
    }
}
