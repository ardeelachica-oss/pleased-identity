package com.pleased.identity.oauth;

import java.util.List;
import java.util.Set;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("identity.partner")
public record PartnerClientProperties(List<PartnerClient> clients) {

    public record PartnerClient(String clientId, String clientSecret, Set<String> redirectUris, Set<String> scopes) {
    }
}
