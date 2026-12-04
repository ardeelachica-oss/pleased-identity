package com.pleased.identity.user;

import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

public class OneTimeCodeAuthenticationToken extends AbstractAuthenticationToken {

    private final String otpToken;
    private final String code;

    public OneTimeCodeAuthenticationToken(String otpToken, String code) {
        super(AuthorityUtils.NO_AUTHORITIES);
        this.otpToken = otpToken;
        this.code = code;
    }

    public String otpToken() {
        return otpToken;
    }

    @Override
    public Object getPrincipal() {
        return otpToken;
    }

    @Override
    public Object getCredentials() {
        return code;
    }
}
