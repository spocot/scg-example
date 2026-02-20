package com.gateway.filter.mapper;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.filter.mapper.MappingProperties.MapperConfig;
import com.gateway.util.JsonLogger;

import lombok.Getter;
import lombok.NoArgsConstructor;
import reactor.core.publisher.Mono;

@Component
public class ResponseMapperGatewayFilterFactory
        extends AbstractGatewayFilterFactory<ResponseMapperGatewayFilterFactory.Config> {

    private final MappingProperties properties;
    private final ObjectMapper objectMapper;
    private final ModifyResponseBodyGatewayFilterFactory modifyResponseBodyFilter;
    private final ApplicationContextHelper contextHelper;
    private final JsonLogger jsonLogger;

    public ResponseMapperGatewayFilterFactory(
            MappingProperties properties,
            ObjectMapper objectMapper,
            ModifyRequestBodyGatewayFilterFactory modifyRequestBodyFilter,
            ModifyResponseBodyGatewayFilterFactory modifyResponseBodyFilter,
            ApplicationContextHelper contextHelper,
            JsonLogger jsonLogger) {
        super(Config.class);
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.modifyResponseBodyFilter = modifyResponseBodyFilter;
        this.contextHelper = contextHelper;
        this.jsonLogger = jsonLogger;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return apply(config.getRouteKey());
    }

    public GatewayFilter apply(String routeKey) {
        jsonLogger.debug("Processing response mapper for route", Map.of("routeKey", routeKey));
        MapperConfig routeConfig = properties.getMappers().get(routeKey);
        if (routeConfig == null) {
            throw new IllegalArgumentException("No payload-remap configuration found for route: " + routeKey);
        }

        Class<?> inputClass = resolveClass(routeConfig.getInputClass());
        Class<?> outputClass = resolveClass(routeConfig.getOutputClass());
        Function<Object, Object> mapper = createMapper(routeConfig, inputClass, outputClass);

        return modifyResponseBodyFilter.apply(c -> c
                .setRewriteFunction(String.class, String.class, (exchange, body) -> {
                    if (body == null || body.isBlank()) {
                        return Mono.empty();
                    }
                    try {
                        Object input = objectMapper.readValue(body, inputClass);
                        Object output = mapper.apply(input);
                        String result = objectMapper.writeValueAsString(output);
                        return Mono.just(result);
                    } catch (Exception e) {
                        jsonLogger.error("Error transforming response body", e, Map.of("routeKey", routeKey));
                        return Mono.error(e);
                    }
                }));
    }

    private Class<?> resolveClass(String className) {
        if (className == null || className.isBlank()) {
            throw new IllegalArgumentException("Class name cannot be null or blank");
        }

        if (className.contains(".")) {
            try {
                return Class.forName(className);
            } catch (ClassNotFoundException e) {
                throw new IllegalArgumentException("Class not found: " + className, e);
            }
        }

        String fullClassName = properties.getBasePackage() + "." + className;
        try {
            return Class.forName(fullClassName);
        } catch (ClassNotFoundException e) {
            throw new IllegalArgumentException("Class not found: " + fullClassName
                    + " (tried short name, provide fully qualified name)", e);
        }
    }

    @SuppressWarnings("unchecked")
    private Function<Object, Object> createMapper(MapperConfig config, Class<?> inputClass, Class<?> outputClass) {
        String mapperBean = config.getMapperBean();
        jsonLogger.debug("Using custom mapper bean", Map.of("mapperBean", mapperBean));
        return exchange -> {
            Object mapper = contextHelper.getBean(mapperBean);
            return ((Function<Object, Object>) mapper).apply(exchange);
        };
    }

    @Override
    public List<String> shortcutFieldOrder() {
        return List.of("routeKey");
    }

    @NoArgsConstructor
    static class Config {
        @Getter
        private String routeKey;

        public void setRouteKey(String routeKey) {
            this.routeKey = routeKey;
        }
    }

    @Component
    public static class ApplicationContextHelper {
        private final org.springframework.context.ApplicationContext context;

        public ApplicationContextHelper(org.springframework.context.ApplicationContext context) {
            this.context = context;
        }

        public Object getBean(String name) {
            return context.getBean(name);
        }
    }
}
