package com.pleased.identity.oauth;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;

import com.pleased.identity.credential.ScopeCatalogue;
import com.pleased.identity.credential.Secrets;
import com.pleased.identity.oauth.PartnerClientProperties.PartnerClient;

@Component
public class PartnerClients {

    private final Map<String, RegisteredClient> clientsById;

    public PartnerClients(PartnerClientProperties partners, OAuthProperties oauth) {
        this.clientsById = partners.clients().stream()
                .map(partner -> toRegisteredClient(partner, oauth))
                .collect(Collectors.toMap(RegisteredClient::getClientId, Function.identity()));
    }

    public Optional<RegisteredClient> find(String clientId) {
        return Optional.ofNullable(clientsById.get(clientId));
    }

    private static RegisteredClient toRegisteredClient(PartnerClient partner, OAuthProperties oauth) {
        validateScopes(partner);
        return RegisteredClient.withId(partner.clientId())
                .clientId(partner.clientId())
                .clientSecret(Secrets.hash(partner.clientSecret()))
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .authorizationGrantType(AuthorizationGrantType.REFRESH_TOKEN)
                .redirectUris(uris -> uris.addAll(partner.redirectUris()))
                .scopes(scopes -> scopes.addAll(partner.scopes()))
                .clientSettings(ClientSettings.builder()
                        .requireProofKey(true)
                        .requireAuthorizationConsent(true)
                        .setting(CredentialRegisteredClientRepository.CLIENT_APPLICATION_ID, partner.clientId())
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenFormat(OAuth2TokenFormat.SELF_CONTAINED)
                        .accessTokenTimeToLive(oauth.accessTokenTtl())
                        .refreshTokenTimeToLive(oauth.refreshTokenTtl())
                        .reuseRefreshTokens(false)
                        .build())
                .build();
    }

    private static void validateScopes(PartnerClient partner) {
        Set<String> unsupported = ScopeCatalogue.unsupported(partner.scopes());
        if (!unsupported.isEmpty()) {
            throw new IllegalStateException("Partner client " + partner.clientId() + " has unsupported scopes: "
                    + String.join(" ", unsupported));
        }
    }
}
