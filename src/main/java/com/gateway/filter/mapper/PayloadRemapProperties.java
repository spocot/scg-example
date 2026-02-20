package com.gateway.filter.mapper;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Data;

@Configuration
@Data
@ConfigurationProperties(prefix = "gateway.payload-remap")
public class PayloadRemapProperties {

    private String basePackage = "com.example";

    private Map<String, RouteRemapConfig> routes = new HashMap<>();

    @Data
    public static class RouteRemapConfig {

        private String inputClass;

        private String outputClass;

        private String mapperBean;
    }
}
