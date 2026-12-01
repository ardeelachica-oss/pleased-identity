package com.pleased.identity.security;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class InternalKeyFilter extends OncePerRequestFilter {

    static final String HEADER = "X-Internal-Key";
    private static final String INTERNAL_CALLER = "internal-caller";

    private final byte[] expectedKey;

    public InternalKeyFilter(String internalKey) {
        this.expectedKey = internalKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (isValid(request.getHeader(HEADER))) {
            SecurityContextHolder.getContext().setAuthentication(
                    UsernamePasswordAuthenticationToken.authenticated(INTERNAL_CALLER, null, List.of()));
        }
        chain.doFilter(request, response);
    }

    private boolean isValid(String presented) {
        return presented != null
                && MessageDigest.isEqual(expectedKey, presented.getBytes(StandardCharsets.UTF_8));
    }
}
