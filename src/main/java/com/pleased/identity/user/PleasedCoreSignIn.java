package com.pleased.identity.user;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import com.pleased.identity.user.PleasedCoreClient.LoginOutcome;

/**
 * Signs a person in with their pleased-core email and password (and one-time code when pleased-core asks for one).
 * The signed-in principal is named by the pleased-core user id, so the token's sub never carries an email.
 */
@Component
public class PleasedCoreSignIn implements AuthenticationProvider {

    public static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    private static final Logger log = LoggerFactory.getLogger(PleasedCoreSignIn.class);

    private final PleasedCoreClient pleasedCore;

    public PleasedCoreSignIn(PleasedCoreClient pleasedCore) {
        this.pleasedCore = pleasedCore;
    }

    @Override
    public Authentication authenticate(Authentication request) {
        try {
            return signedIn(logIn(request));
        } catch (RestClientException e) {
            log.warn("pleased-core sign-in unavailable: {}", e.getClass().getSimpleName());
            throw new AuthenticationServiceException("pleased-core unavailable");
        }
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication)
                || OneTimeCodeAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private LoginOutcome logIn(Authentication request) {
        if (request instanceof OneTimeCodeAuthenticationToken code) {
            return pleasedCore.verifyCode(code.otpToken(), String.valueOf(code.getCredentials()));
        }
        return pleasedCore.logIn(request.getName(), String.valueOf(request.getCredentials()));
    }

    private Authentication signedIn(LoginOutcome outcome) {
        return switch (outcome) {
            case LoginOutcome.SignedIn session -> asSignedInUser(session);
            case LoginOutcome.CodeRequired challenge -> throw new OneTimeCodeRequiredException(challenge.otpToken());
            case LoginOutcome.Refused refused -> {
                log.info("pleased-core refused sign-in, code {}", refused.code());
                throw new BadCredentialsException("Refused by pleased-core");
            }
        };
    }

    private Authentication asSignedInUser(LoginOutcome.SignedIn session) {
        List<GrantedAuthority> authorities = authoritiesOf(session);
        User user = new User(String.valueOf(session.userId()), "", authorities);
        log.info("Signed in pleased-core user {}", session.userId());
        return UsernamePasswordAuthenticationToken.authenticated(user, null, authorities);
    }

    // pleased-core's session is only borrowed to read the role, so it is closed straight away.
    private List<GrantedAuthority> authoritiesOf(LoginOutcome.SignedIn session) {
        try {
            return pleasedCore.isAdmin(session.sessionToken())
                    ? AuthorityUtils.createAuthorityList(ADMIN_AUTHORITY)
                    : AuthorityUtils.NO_AUTHORITIES;
        } finally {
            logOut(session);
        }
    }

    private void logOut(LoginOutcome.SignedIn session) {
        try {
            pleasedCore.logOut(session.sessionToken());
        } catch (RestClientException e) {
            log.warn("pleased-core logout failed for user {}: {}", session.userId(), e.getClass().getSimpleName());
        }
    }
}
