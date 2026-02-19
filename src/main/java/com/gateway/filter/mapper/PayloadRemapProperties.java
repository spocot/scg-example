package com.gateway.filter.mapper;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

@Validated
@Data
@NoArgsConstructor
@AllArgsConstructor
@ConfigurationProperties(prefix = "gateway.payload-remap")
public class PayloadRemapProperties {

    private String basePackage = "com.example";

    @Valid
    private Map<String, RouteRemapConfig> routes = new HashMap<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RouteRemapConfig {

        @NotBlank
        private String inputClass;

        @NotBlank
        private String outputClass;

        private String mapperBean;

        private boolean useModelMapper = false;
    }
}
