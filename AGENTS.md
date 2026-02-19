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

# Run tests with verbose output
./mvnw test -X

# Skip tests during build
./mvnw clean install -DskipTests

# Package without running tests
./mvnw package -DskipTests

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

- Group imports in the following order (each group separated by blank line):
  1. Java/JDK imports
  2. Spring Framework imports
  3. Third-party library imports
  4. Project local imports
- Use wildcard imports sparingly (avoid `import com.example.*`)
- Do NOT use static imports except for test assertions

Example:
```java
import java.time.Instant;
import java.util.Map;

import org.springframework.cloud.gateway.filter.GatewayFilter;
import org.springframework.cloud.gateway.filter.factory.AbstractGatewayFilterFactory;
import org.springframework.http.HttpHeaders;

import com.fasterxml.jackson.databind.ObjectMapper;

import com.gateway.config.GatewayProperties;
```

### Formatting

- Indentation: 4 spaces (no tabs)
- Line length: 120 characters maximum
- One statement per line
- Opening brace on same line, closing brace on new line
- Use braces even for single-line if/for statements
- Add blank line between method definitions

### Types

- Use interfaces over concrete classes where possible
- Prefer immutable types
- Use `var` for local variable type inference when type is obvious from right side
- Always specify generic types (no raw types)
- Use appropriate collection types: List for ordered, Set for uniqueness, Map for key-value

### Naming Conventions

| Element | Convention | Example |
|---------|------------|---------|
| Class | PascalCase | `SAMLHeaderFilter` |
| Interface | PascalCase | `GatewayFilter` |
| Enum | PascalCase | `LogLevel` |
| Method | camelCase | `addSAMLHeader()` |
| Variable | camelCase | `requestPath` |
| Constant | UPPER_SNAKE | `DEFAULT_TIMEOUT` |
| Package | lowercase | `com.gateway.filter` |
| Test Class | PascalCase + Test suffix | `SAMLHeaderFilterTest` |
| Test Method | camelCase + descriptive | `shouldAddHeaderWhenRequestMatches()` |

### Error Handling

- Use specific exception types (not generic `Exception`)
- Never catch `Throwable` or `Error`
- Always log exceptions before rethrowing
- Use custom exceptions for domain-specific errors
- Include context in exception messages
- Do NOT silently swallow exceptions

Example:
```java
try {
    exchange = client.get().uri(targetUri).retrieve().bodyToMono(String.class);
} catch (WebClientException e) {
    log.error("Failed to call downstream service: {}", targetUri, e);
    throw new DownstreamServiceException("Service unavailable: " + targetUri, e);
}
```

### Logging

- Use appropriate log levels:
  - ERROR: Application errors requiring attention
  - WARN: Unexpected but recoverable issues
  - INFO: Key business events
  - DEBUG: Detailed debugging information
- Never log sensitive data (passwords, tokens, credentials)
- Use structured logging with parameters: `log.info("Request received: path={}", path)`
- Include correlation IDs for request tracing

### Spring Cloud Gateway Specific

- Implement `GlobalFilter` for cross-cutting concerns
- Use `GatewayFilter` for route-specific filtering
- Return `Mono<Void>` for filter chain continuation
- Always call `chain.filter(exchange)` to continue the chain
- Use `ServerWebExchange` for request/response manipulation

### Configuration

- Use `@ConfigurationProperties` for type-safe configuration
- Validate configuration with `@Validated`
- Provide sensible defaults
- Document all configuration properties with Javadoc

### Testing

- Test class per production class
- Use descriptive test method names: `shouldReturn401WhenTokenMissing()`
- Follow AAA pattern: Arrange, Act, Assert
- Use mocking appropriately (Mockito)
- Test edge cases and error scenarios
- Keep tests fast (< 100ms where possible)
- Use `@SpringBootTest` sparingly; prefer unit tests

Example test:
```java
@SpringBootTest
class SAMLHeaderFilterTest {

    @Test
    void shouldAddAuthorizationHeaderWhenFilterApplied() {
        // Arrange
        ServerWebExchange exchange = mock(ServerWebExchange.class);
        when(exchange.getRequest()).thenReturn(mock(ServerHttpRequest.class));

        // Act
        SAMLHeaderFilter filter = new SAMLHeaderFilter("test-token");
        filter.filter(exchange, chain);

        // Assert
        verify(chain).filter(exchange);
    }
}
```

### Documentation

- Javadoc on all public classes and methods
- Include param descriptions for complex methods
- Update Javadoc when changing behavior
- Do NOT document obvious code

### File Organization

```
src/
├── main/
│   ├── java/
│   │   └── com/gateway/
│   │       ├── GatewayApplication.java
│   │       ├── config/
│   │       ├── filter/
│   │       ├── handler/
│   │       └── properties/
│   └── resources/
│       └── application.yml
└── test/
    └── java/
        └── com/gateway/
            └── (mirror of main package structure)
```

## File Creation Rules

- Never create new files without reading existing similar files first to match style
- Always prefer editing existing files over creating new ones
- When creating new components, follow existing naming and structure patterns
- Create corresponding test files for new production classes
