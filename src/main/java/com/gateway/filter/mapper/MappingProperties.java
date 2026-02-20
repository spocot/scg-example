package com.gateway.filter.mapper;

import java.util.HashMap;
import java.util.Map;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import lombok.Data;

@Configuration
@Data
@ConfigurationProperties(prefix = "gateway.mapping")
public class MappingProperties {

    private String basePackage = "com.example";

    private Map<String, MapperConfig> mappers = new HashMap<>();

    @Data
    public static class MapperConfig {

        private String inputClass;

        private String outputClass;

        private String mapperBean;
    }
}
