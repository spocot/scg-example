package com.gateway.config;

import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.util.Collections;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.boot.context.event.ApplicationStartedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
public class SSLConfiguration {

    private static final Logger log = LoggerFactory.getLogger(SSLConfiguration.class);

    private final GatewayProperties gatewayProperties;

    public SSLConfiguration(GatewayProperties gatewayProperties) {
        this.gatewayProperties = gatewayProperties;
    }

    @EventListener(ApplicationStartedEvent.class)
    public void configureSsl() {
        if (!gatewayProperties.getSsl().isEnabled()) {
            log.info("Custom SSL trust store not enabled");
            return;
        }

        String trustStorePath = gatewayProperties.getSsl().getTrustStore();
        String trustStorePassword = gatewayProperties.getSsl().getTrustStorePassword();
        String trustStoreType = gatewayProperties.getSsl().getTrustStoreType();

        if (trustStorePath == null || trustStorePath.isBlank()) {
            log.warn("SSL enabled but trust store path is not configured");
            return;
        }

        try {
            System.setProperty("javax.net.ssl.trustStore", trustStorePath);
            System.setProperty("javax.net.ssl.trustStorePassword", trustStorePassword);
            System.setProperty("javax.net.ssl.trustStoreType", trustStoreType);

            KeyStore trustStore = KeyStore.getInstance(trustStoreType);
            try (FileInputStream fis = new FileInputStream(trustStorePath)) {
                trustStore.load(fis, trustStorePassword.toCharArray());
            }

            log.info("Custom SSL trust store configured successfully: {}", trustStorePath);
            log.info("Trust store type: {}, contains {} entries", trustStoreType, trustStore.size());

            for (String alias : Collections.list(trustStore.aliases())) {
                if (trustStore.isCertificateEntry(alias)) {
                    X509Certificate cert = (X509Certificate) trustStore.getCertificate(alias);
                    log.info("Trusted certificate: {} - {}", alias, cert.getSubjectX500Principal());
                }
            }

        } catch (Exception e) {
            log.error("Failed to configure custom SSL trust store: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to configure custom SSL trust store", e);
        }
    }
}
