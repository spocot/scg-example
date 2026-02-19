package com.gateway.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Validated
@ConfigurationProperties(prefix = "gateway")
public class GatewayProperties {

    @Valid
    private SAMLHeaderProperties saml = new SAMLHeaderProperties();

    @Valid
    private TimeoutProperties timeout = new TimeoutProperties();

    @Valid
    private LoggingProperties logging = new LoggingProperties();

    public SAMLHeaderProperties getSaml() {
        return saml;
    }

    public void setSaml(SAMLHeaderProperties saml) {
        this.saml = saml;
    }

    public TimeoutProperties getTimeout() {
        return timeout;
    }

    public void setTimeout(TimeoutProperties timeout) {
        this.timeout = timeout;
    }

    public LoggingProperties getLogging() {
        return logging;
    }

    public void setLogging(LoggingProperties logging) {
        this.logging = logging;
    }

    public static class SAMLHeaderProperties {

        @NotBlank
        private String name = "Authorization";

        @NotBlank
        private String value = "placeholder-saml-assertion";

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }
    }

    public static class TimeoutProperties {

        @NotNull
        private Long read = 60000L;

        @NotNull
        private Long connect = 60000L;

        public Long getRead() {
            return read;
        }

        public void setRead(Long read) {
            this.read = read;
        }

        public Long getConnect() {
            return connect;
        }

        public void setConnect(Long connect) {
            this.connect = connect;
        }
    }

    public static class LoggingProperties {

        private boolean enabled = true;

        private boolean logRequestBody = false;

        private boolean logResponseBody = false;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public boolean isLogRequestBody() {
            return logRequestBody;
        }

        public void setLogRequestBody(boolean logRequestBody) {
            this.logRequestBody = logRequestBody;
        }

        public boolean isLogResponseBody() {
            return logResponseBody;
        }

        public void setLogResponseBody(boolean logResponseBody) {
            this.logResponseBody = logResponseBody;
        }
    }
}
