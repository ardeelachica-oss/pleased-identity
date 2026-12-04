package com.pleased.identity.user;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("identity.pleased-core")
public record PleasedCoreProperties(String url, String brandSubdomain, String workspaceId, Duration connectTimeout,
        Duration readTimeout) {
}
