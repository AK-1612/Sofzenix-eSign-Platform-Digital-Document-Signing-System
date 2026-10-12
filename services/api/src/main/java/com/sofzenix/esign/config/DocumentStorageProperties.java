package com.sofzenix.esign.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.storage.documents")
public record DocumentStorageProperties(Path localRoot) {
}
