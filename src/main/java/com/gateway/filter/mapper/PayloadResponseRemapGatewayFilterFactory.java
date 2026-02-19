package com.gateway.filter.mapper;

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
import reactor.core.publisher.Mono;

import org.modelmapper.ModelMapper;

@Component
public class PayloadResponseRemapGatewayFilterFactory
        extends AbstractGatewayFilterFactory<RouteRemapConfig> {

    private static final Logger log = LoggerFactory.getLogger(PayloadResponseRemapGatewayFilterFactory.class);

    private final PayloadRemapProperties properties;
    private final ObjectMapper objectMapper;
    private final ModelMapper modelMapper;
    private final ModifyResponseBodyGatewayFilterFactory modifyResponseBodyFilter;
    private final ApplicationContextHelper contextHelper;

    public PayloadResponseRemapGatewayFilterFactory(
            PayloadRemapProperties properties,
            ObjectMapper objectMapper,
            ModelMapper modelMapper,
            ModifyRequestBodyGatewayFilterFactory modifyRequestBodyFilter,
            ModifyResponseBodyGatewayFilterFactory modifyResponseBodyFilter,
            ApplicationContextHelper contextHelper) {
        super(RouteRemapConfig.class);
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.modelMapper = modelMapper;
        this.modifyResponseBodyFilter = modifyResponseBodyFilter;
        this.contextHelper = contextHelper;
    }

    @Override
    public GatewayFilter apply(RouteRemapConfig config) {
        Class<?> inputClass = resolveClass(config.getInputClass());
        Class<?> outputClass = resolveClass(config.getOutputClass());
        Function<Object, Object> mapper = createMapper(config, inputClass, outputClass);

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
        if (mapperBean != null && !mapperBean.isBlank()) {
            log.debug("Using custom mapper bean: {}", mapperBean);
            return exchange -> {
                Object mapper = contextHelper.getBean(mapperBean);
                return ((Function<Object, Object>) mapper).apply(exchange);
            };
        }

        if (config.isUseModelMapper()) {
            log.debug("Using ModelMapper for transformation");
            return source -> modelMapper.map(source, outputClass);
        }

        log.debug("Using default Jackson ObjectMapper for transformation");
        return source -> {
            try {
                return objectMapper.convertValue(source, outputClass);
            } catch (IllegalArgumentException e) {
                log.warn("Jackson mapping failed, falling back to model mapper: {}", e.getMessage());
                return modelMapper.map(source, outputClass);
            }
        };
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
