package com.gateway.util;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.Data;

@Component
public class JsonLogger {

    private static final Logger log = LoggerFactory.getLogger(JsonLogger.class);

    private final ObjectMapper objectMapper;

    public JsonLogger(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void info(String message) {
        logJson("INFO", message, null, null);
    }

    public void info(String message, Map<String, Object> additionalFields) {
        logJson("INFO", message, additionalFields, null);
    }

    public void error(String message, Throwable throwable) {
        logJson("ERROR", message, null, throwable);
    }

    public void error(String message, Throwable throwable, Map<String, Object> additionalFields) {
        logJson("ERROR", message, additionalFields, throwable);
    }

    public void warn(String message) {
        logJson("WARN", message, null, null);
    }

    public void warn(String message, Throwable throwable) {
        logJson("WARN", message, null, throwable);
    }

    public void debug(String message) {
        logJson("DEBUG", message, null, null);
    }

    public void debug(String message, Map<String, Object> additionalFields) {
        logJson("DEBUG", message, additionalFields, null);
    }

    private void logJson(String level, String message, Map<String, Object> additionalFields, Throwable throwable) {
        Map<String, String> mdcContext = MDC.getCopyOfContextMap();

        DatadogLogEntry logEntry = new DatadogLogEntry();
        logEntry.setTimestamp(Instant.now().toString());
        logEntry.setLevel(level);
        logEntry.setMessage(message);
        logEntry.setLoggerName(getLoggerName());
        logEntry.setThreadName(Thread.currentThread().getName());

        Map<String, Object> extra = new LinkedHashMap<>();

        if (mdcContext != null) {
            for (Map.Entry<String, String> entry : mdcContext.entrySet()) {
                extra.put(entry.getKey(), entry.getValue());
            }
        }

        if (additionalFields != null) {
            extra.putAll(additionalFields);
        }

        if (throwable != null) {
            logEntry.setErrorMessage(throwable.getMessage());
            logEntry.setErrorKind(throwable.getClass().getSimpleName());
            extra.put("stackTrace", getStackTrace(throwable));
        }

        logEntry.setExtra(extra);

        String json = serialize(logEntry);

        switch (level) {
            case "ERROR":
                log.error("{}", json);
                break;
            case "WARN":
                log.warn("{}", json);
                break;
            case "INFO":
                log.info("{}", json);
                break;
            default:
                log.debug("{}", json);
        }
    }

    private String getLoggerName() {
        StackTraceElement[] stackTrace = Thread.currentThread().getStackTrace();
        for (StackTraceElement element : stackTrace) {
            String className = element.getClassName();
            if (!className.equals(JsonLogger.class.getName())
                    && !className.startsWith("org.slf4j")
                    && !className.startsWith("java.lang")) {
                return className;
            }
        }
        return "unknown";
    }

    private String serialize(DatadogLogEntry logEntry) {
        try {
            return objectMapper.writeValueAsString(logEntry);
        } catch (JsonProcessingException e) {
            log.warn("Failed to serialize log entry", e);
            return "{}";
        }
    }

    private String getStackTrace(Throwable throwable) {
        StringBuilder sb = new StringBuilder();
        for (StackTraceElement element : throwable.getStackTrace()) {
            sb.append(element.toString()).append("\n");
        }
        return sb.toString();
    }

    @Data
    public static class DatadogLogEntry {
        private String timestamp;
        private String level;
        private String message;
        private String loggerName;
        private String threadName;
        private String errorMessage;
        private String errorKind;
        private Map<String, Object> extra;
    }
}
