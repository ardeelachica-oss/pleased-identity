package com.pleased.identity.user;

import org.springframework.security.core.AuthenticationException;

public class OneTimeCodeRequiredException extends AuthenticationException {

    private final String otpToken;

    public OneTimeCodeRequiredException(String otpToken) {
        super("pleased-core asks for a one-time code");
        this.otpToken = otpToken;
    }

    public String otpToken() {
        return otpToken;
    }
}
