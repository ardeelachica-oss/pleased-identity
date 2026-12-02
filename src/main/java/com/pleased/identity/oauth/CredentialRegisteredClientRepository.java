package com.pleased.identity.oauth;

import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.security.oauth2.core.ClientAuthenticationMethod;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClient;
import org.springframework.security.oauth2.server.authorization.client.RegisteredClientRepository;
import org.springframework.security.oauth2.server.authorization.settings.ClientSettings;
import org.springframework.security.oauth2.server.authorization.settings.OAuth2TokenFormat;
import org.springframework.security.oauth2.server.authorization.settings.TokenSettings;
import org.springframework.stereotype.Component;

import com.pleased.identity.credential.Credential;
import com.pleased.identity.credential.CredentialStore;
import com.pleased.identity.credential.CredentialType;

@Component
public class CredentialRegisteredClientRepository implements RegisteredClientRepository {

    static final String WORKSPACE_ID = "pleased.workspace_id";
    static final String CLIENT_APPLICATION_ID = "pleased.client_application_id";

    private final CredentialStore credentials;
    private final PartnerClients partners;
    private final OAuthProperties properties;

    public CredentialRegisteredClientRepository(CredentialStore credentials, PartnerClients partners,
            OAuthProperties properties) {
        this.credentials = credentials;
        this.partners = partners;
        this.properties = properties;
    }

    @Override
    public void save(RegisteredClient registeredClient) {
        throw new UnsupportedOperationException("OAuth clients are issued through /api/v1/i credentials");
    }

    @Override
    public RegisteredClient findById(String id) {
        return findByClientId(id);
    }

    @Override
    public RegisteredClient findByClientId(String clientId) {
        return partners.find(clientId).orElseGet(() -> findCredentialClient(clientId));
    }

    private RegisteredClient findCredentialClient(String clientId) {
        return credentials.find(clientId)
                .filter(credential -> credential.type() == CredentialType.OAUTH_CLIENT_SECRET)
                .filter(Credential::isActive)
                .map(this::toRegisteredClient)
                .orElse(null);
    }

    private RegisteredClient toRegisteredClient(Credential credential) {
        return RegisteredClient.withId(credential.id())
                .clientId(credential.id())
                .clientSecret(credential.secretHash())
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_BASIC)
                .clientAuthenticationMethod(ClientAuthenticationMethod.CLIENT_SECRET_POST)
                .authorizationGrantType(AuthorizationGrantType.CLIENT_CREDENTIALS)
                .scopes(scopes -> scopes.addAll(credential.scopes()))
                .clientSettings(ClientSettings.builder()
                        .setting(WORKSPACE_ID, credential.workspaceId())
                        .setting(CLIENT_APPLICATION_ID, credential.clientApplicationId())
                        .build())
                .tokenSettings(TokenSettings.builder()
                        .accessTokenFormat(OAuth2TokenFormat.SELF_CONTAINED)
                        .accessTokenTimeToLive(properties.accessTokenTtl())
                        .build())
                .build();
    }
}
