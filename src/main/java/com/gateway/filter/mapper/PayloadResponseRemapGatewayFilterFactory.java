package com.gateway.filter.mapper;

import java.util.List;
import java.util.function.Function;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyRequestBodyGatewayFilterFactory;
import org.springframework.cloud.gateway.filter.factory.rewrite.ModifyResponseBodyGatewayFilterFactory;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gateway.filter.mapper.PayloadRemapProperties.RouteRemapConfig;

import lombok.Getter;
import lombok.NoArgsConstructor;
import reactor.core.publisher.Mono;

@Component
public class PayloadResponseRemapGatewayFilterFactory
        extends AbstractGatewayFilterFactory<PayloadResponseRemapGatewayFilterFactory.Config> {

    private static final Logger log = LoggerFactory.getLogger(PayloadResponseRemapGatewayFilterFactory.class);

    private final PayloadRemapProperties properties;
    private final ObjectMapper objectMapper;
    private final ModifyResponseBodyGatewayFilterFactory modifyResponseBodyFilter;
    private final ApplicationContextHelper contextHelper;

    public PayloadResponseRemapGatewayFilterFactory(
            PayloadRemapProperties properties,
            ObjectMapper objectMapper,
            ModifyRequestBodyGatewayFilterFactory modifyRequestBodyFilter,
            ModifyResponseBodyGatewayFilterFactory modifyResponseBodyFilter,
            ApplicationContextHelper contextHelper) {
        super(Config.class);
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.modifyResponseBodyFilter = modifyResponseBodyFilter;
        this.contextHelper = contextHelper;
    }

    @Override
    public GatewayFilter apply(Config config) {
        return apply(config.getRouteKey());
    }

    public GatewayFilter apply(String routeKey) {
        log.debug("Current properties for route: {}", properties.toString());
        RouteRemapConfig routeConfig = properties.getRoutes().get(routeKey);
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
                        log.error("Error transforming response body", e);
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
    private Function<Object, Object> createMapper(RouteRemapConfig config, Class<?> inputClass, Class<?> outputClass) {
        String mapperBean = config.getMapperBean();
        log.debug("Using custom mapper bean: {}", mapperBean);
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
            log.debug("Setting routeKey in Config: {}", routeKey);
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
