package com.pleased.identity.user;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("identity.demo")
public record StubUserProperties(List<StubUser> users, String userPassword) {
}
