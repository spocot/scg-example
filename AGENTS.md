# AGENTS.md

This document provides guidelines for agentic coding agents operating in this repository.

## Project Overview

- **Project Type**: Java 21 Spring Boot Application (Spring Cloud Gateway)
- **Build Tool**: Maven
- **Framework**: Spring Boot 3.2.x with Spring Cloud Gateway
- **Purpose**: Generic passthrough gateway that accepts requests, adds a SAML header, and routes to configured downstream endpoints

## Build Commands

```bash
# Build the project
./mvnw clean install

# Run the application
./mvnw spring-boot:run

# Run tests
./mvnw test

# Run a single test class
./mvnw test -Dtest=ClassNameTest

# Run a single test method
./mvnw test -Dtest=ClassNameTest#methodName

# Skip tests during build
./mvnw clean install -DskipTests

# Run checkstyle verification
./mvnw checkstyle:check

# Run all validations (checkstyle, tests, etc.)
./mvnw verify
```

## Code Style Guidelines

### General Principles

- Write clean, readable code over clever code
- Keep methods short and focused (single responsibility)
- Use meaningful variable and method names
- Avoid magic numbers - use constants or configuration properties

### Java Language

- **Java Version**: 21 (minimum)
- **Package Naming**: Lowercase, reverse domain (e.g., `com.gateway`)
- **Class Naming**: PascalCase (e.g., `SAMLHeaderFilter`)
- **Method/Variable Naming**: camelCase (e.g., `addHeader()`, `requestPath`)
- **Constants**: UPPER_SNAKE_CASE (e.g., `DEFAULT_TIMEOUT`)

### Imports

Group imports in the following order (separated by blank lines):
1. Java/JDK imports
2. Spring Framework imports
3. Third-party library imports
4. Project local imports

Avoid wildcard imports (`import com.example.*`).

### Formatting

- Indentation: 4 spaces (no tabs)
- Line length: 120 characters maximum
- One statement per line
- Opening brace on same line, closing brace on new line
- Use braces even for single-line statements
- Blank line between method definitions

### Types

- Use interfaces over concrete classes where possible
- Prefer immutable types
- Use `var` for local variable type inference when type is obvious
- Always specify generic types (no raw types)
- Use appropriate collections: List (ordered), Set (unique), Map (key-value)

### Naming Conventions

| Element | Convention | Example |
|---------|------------|---------|
| Class | PascalCase | `SAMLHeaderFilter` |
| Interface | PascalCase | `GatewayFilter` |
| Method | camelCase | `addSAMLHeader()` |
| Variable | camelCase | `requestPath` |
| Constant | UPPER_SNAKE | `DEFAULT_TIMEOUT` |
| Test Class | PascalCase + Test | `SAMLHeaderFilterTest` |

### Error Handling

- Use specific exception types (not generic `Exception`)
- Never catch `Throwable` or `Error`
- Always log exceptions before rethrowing
- Include context in exception messages
- Do NOT silently swallow exceptions

### Logging

- Use appropriate log levels: ERROR, WARN, INFO, DEBUG
- Never log sensitive data (passwords, tokens, credentials)
- Use structured logging: `log.info("Request received: path={}", path)`
- Include correlation IDs for request tracing

### Spring Cloud Gateway Specific

- Implement `GlobalFilter` for cross-cutting concerns
- Use `GatewayFilter` for route-specific filtering
- Return `Mono<Void>` for filter chain continuation
- Always call `chain.filter(exchange)` to continue the chain
- Use `ServerWebExchange` for request/response manipulation

### Configuration

- Use `@ConfigurationProperties` for type-safe configuration
- Validate with `@Validated`
- Provide sensible defaults

### Testing

- Test class per production class
- Descriptive method names: `shouldReturn401WhenTokenMissing()`
- Follow AAA pattern: Arrange, Act, Assert
- Use mocking (Mockito)
- Test edge cases and error scenarios

### File Organization

```
src/
├── main/java/com/gateway/
│   ├── GatewayApplication.java
│   ├── config/
│   ├── filter/
│   └── handler/
├── main/resources/
│   └── application.yml
└── test/java/com/gateway/
    └── (mirrors main package)
```

## File Creation Rules

- Read existing similar files first to match style
- Prefer editing over creating new files
- Follow existing naming and structure patterns
- Create corresponding test files for new production classes

## Logging Guidelines

- All logging MUST use the centralized `JsonLogger` utility for Datadog-compatible JSON output
- NEVER use direct `LoggerFactory.getLogger()` for application logs (only for internal JsonLogger)
- Always include MDC context in log messages using the JsonLogger methods
- Log format must be JSON with fields: timestamp, level, message, loggerName, threadName, extra
- Example usage:
  ```java
  private final JsonLogger jsonLogger;
  
  // In constructor or via dependency injection
  jsonLogger.info("Request received", Map.of("path", path, "method", method));
  jsonLogger.error("Error occurred", exception, Map.of("correlationId", correlationId));
  ```

## SSL/TLS Configuration

- Use `GatewayProperties.SSLProperties` for custom trust store configuration
- Configure via `application.yml` under `gateway.ssl` prefix
- Always set sensible defaults in configuration classes
