package com.pleased.identity.user;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * pleased-core's existing agent login, used as the PoC's stand-in for the internal credential check (epic ID4).
 */
@Component
public class PleasedCoreClient {

    private static final int SUCCESS = 10000;
    private static final String ACCESS_TOKEN_HEADER = "pl-access-token";
    private static final String BRAND_HEADER = "brand-subdomain";
    private static final String ADMIN_PRIVILEGE = "IS_ADMIN";
    private static final ParameterizedTypeReference<CoreResponse<CoreUser>> USER_RESPONSE =
            new ParameterizedTypeReference<>() {
            };
    private static final ParameterizedTypeReference<CoreResponse<CoreRole>> ROLE_RESPONSE =
            new ParameterizedTypeReference<>() {
            };

    private final RestClient http;
    private final String brandSubdomain;

    public PleasedCoreClient(RestClient.Builder builder, PleasedCoreProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(properties.connectTimeout());
        requestFactory.setReadTimeout(properties.readTimeout());
        this.http = builder.baseUrl(properties.url())
                .requestFactory(requestFactory)
                // pleased-core reports failures in the body's code; read it whatever the HTTP status
                .defaultStatusHandler(status -> true, (request, response) -> {
                })
                .build();
        this.brandSubdomain = properties.brandSubdomain();
    }

    public LoginOutcome logIn(String email, String password) {
        return outcomeOf(post("/api/v1/auth/login", Map.of("email", email, "password", password)));
    }

    public LoginOutcome verifyCode(String otpToken, String code) {
        return outcomeOf(post("/api/v1/auth/login/verify", Map.of("otpToken", otpToken, "otp", code)));
    }

    public boolean isAdmin(String sessionToken) {
        CoreResponse<CoreRole> response = http.get()
                .uri("/api/v1/support/users/privileges")
                .header(ACCESS_TOKEN_HEADER, sessionToken)
                .header(BRAND_HEADER, brandSubdomain)
                .retrieve()
                .body(ROLE_RESPONSE);
        return isSuccess(response) && response.data().privileges().contains(ADMIN_PRIVILEGE);
    }

    public void logOut(String sessionToken) {
        http.post()
                .uri("/api/v1/auth/logout")
                .header(ACCESS_TOKEN_HEADER, sessionToken)
                .header(BRAND_HEADER, brandSubdomain)
                .retrieve()
                .toBodilessEntity();
    }

    private CoreResponse<CoreUser> post(String path, Map<String, String> body) {
        return http.post().uri(path).body(body).retrieve().body(USER_RESPONSE);
    }

    private static LoginOutcome outcomeOf(CoreResponse<CoreUser> response) {
        if (!isSuccess(response)) {
            return new LoginOutcome.Refused(Optional.ofNullable(response).map(CoreResponse::code).orElse(0));
        }
        CoreUser user = response.data();
        if (Boolean.TRUE.equals(user.otpRequired())) {
            return new LoginOutcome.CodeRequired(user.otpToken());
        }
        return new LoginOutcome.SignedIn(user.id(), user.token());
    }

    private static boolean isSuccess(CoreResponse<?> response) {
        return response != null && response.code() == SUCCESS && response.data() != null;
    }

    public sealed interface LoginOutcome {

        record SignedIn(int userId, String sessionToken) implements LoginOutcome {
        }

        record CodeRequired(String otpToken) implements LoginOutcome {
        }

        record Refused(int code) implements LoginOutcome {
        }
    }

    private record CoreResponse<T>(int code, T data) {
    }

    private record CoreUser(Integer id, String token, Boolean otpRequired, String otpToken) {
    }

    private record CoreRole(Set<String> privileges) {
    }
}
