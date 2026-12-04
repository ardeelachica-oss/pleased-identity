package com.pleased.identity.security;

import java.io.IOException;
import java.util.Optional;

import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import com.pleased.identity.user.OneTimeCodeAuthenticationToken;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

/**
 * Second sign-in step: the code pleased-core emailed, checked against the challenge the password step left in the
 * session. On success the browser returns to the saved /oauth2/authorize request, as after a password-only sign-in.
 */
public class OneTimeCodeFilter extends AbstractAuthenticationProcessingFilter {

    public static final String CODE_PAGE = "/login/code";
    static final String OTP_TOKEN_ATTRIBUTE = OneTimeCodeFilter.class.getName() + ".OTP_TOKEN";

    public OneTimeCodeFilter(AuthenticationManager authenticationManager) {
        super(PathPatternRequestMatcher.withDefaults().matcher(HttpMethod.POST, CODE_PAGE), authenticationManager);
        setSecurityContextRepository(new HttpSessionSecurityContextRepository());
        setSessionAuthenticationStrategy(new ChangeSessionIdAuthenticationStrategy());
        setAuthenticationFailureHandler(new SimpleUrlAuthenticationFailureHandler(CODE_PAGE + "?error"));
    }

    static boolean isWaitingForCode(HttpSession session) {
        return session != null && session.getAttribute(OTP_TOKEN_ATTRIBUTE) != null;
    }

    @Override
    public Authentication attemptAuthentication(HttpServletRequest request, HttpServletResponse response) {
        String otpToken = Optional.ofNullable(request.getSession(false))
                .map(session -> (String) session.getAttribute(OTP_TOKEN_ATTRIBUTE))
                .orElseThrow(() -> new BadCredentialsException("No sign-in is waiting for a code"));
        String code = Optional.ofNullable(request.getParameter("code")).orElse("").trim();
        return getAuthenticationManager().authenticate(new OneTimeCodeAuthenticationToken(otpToken, code));
    }

    @Override
    protected void successfulAuthentication(HttpServletRequest request, HttpServletResponse response,
            FilterChain chain, Authentication authResult) throws IOException, ServletException {
        request.getSession().removeAttribute(OTP_TOKEN_ATTRIBUTE);
        super.successfulAuthentication(request, response, chain, authResult);
    }
}
