package com.gateway.filter.apiauth;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Configuration
@Data
@NoArgsConstructor
@AllArgsConstructor
@ConfigurationProperties(prefix = "gateway.api-auth")
public class ApiAuthProperties {

    private String clientIdHeader = "X-IBM-Client-Id";

    private String clientSecretHeader = "X-IBM-Client-Secret";

    private Map<String, RouteAuthConfig> credentials = new HashMap<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteAuthConfig {

        private String clientIdHeader;

        private String clientSecretHeader;

        private String clientId;

        private String clientSecret;
    }
}
