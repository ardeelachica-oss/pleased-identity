package com.pleased.identity.oauth;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("identity.oauth")
public record OAuthProperties(String issuer, String audience, Duration accessTokenTtl, Duration refreshTokenTtl) {
}
