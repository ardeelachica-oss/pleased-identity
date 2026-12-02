package com.pleased.identity.user;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Stand-in for pleased-core's users until login is delegated there. Users sign in with their email; the signed-in
 * principal is named by the user id, so the token's sub never carries an email.
 */
@Component
public class StubUserDirectory {

    public static final String ADMIN_AUTHORITY = "ROLE_" + StubUser.Role.ADMIN.name();

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Map<String, StubUser> usersById;
    private final Map<String, StubUser> usersByEmail;
    private final String passwordHash;

    public StubUserDirectory(StubUserProperties properties) {
        this.usersById = properties.users().stream().collect(Collectors.toMap(StubUser::id, Function.identity()));
        this.usersByEmail = properties.users().stream()
                .collect(Collectors.toMap(user -> normalized(user.email()), Function.identity()));
        this.passwordHash = passwordEncoder.encode(properties.userPassword());
    }

    public Optional<StubUser> findById(String id) {
        return Optional.ofNullable(usersById.get(id));
    }

    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider(this::loadByEmail);
        provider.setPasswordEncoder(passwordEncoder);
        return provider;
    }

    private UserDetails loadByEmail(String email) {
        StubUser user = Optional.ofNullable(usersByEmail.get(normalized(email)))
                .orElseThrow(() -> new UsernameNotFoundException("Unknown user"));
        return User.withUsername(user.id())
                .password(passwordHash)
                .authorities(user.authority())
                .build();
    }

    private static String normalized(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
