package com.pleased.identity.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.pleased.identity.user.OneTimeCodeRequiredException;
import com.pleased.identity.user.PleasedCoreSignIn;

@Configuration
public class SecurityConfig {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE + 1)
    SecurityFilterChain signInPages(HttpSecurity http, PleasedCoreSignIn pleasedCore) throws Exception {
        AuthenticationManager signIn = new ProviderManager(pleasedCore);
        return http
                .securityMatcher("/login", OneTimeCodeFilter.CODE_PAGE, "/assets/**")
                .authenticationManager(signIn)
                .formLogin(form -> form.loginPage("/login").failureHandler(askForCodeOrShowError()))
                .addFilterAfter(new OneTimeCodeFilter(signIn), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
                .build();
    }

    private static AuthenticationFailureHandler askForCodeOrShowError() {
        AuthenticationFailureHandler showError = new SimpleUrlAuthenticationFailureHandler("/login?error");
        return (request, response, exception) -> {
            if (exception instanceof OneTimeCodeRequiredException codeRequired) {
                request.getSession().setAttribute(OneTimeCodeFilter.OTP_TOKEN_ATTRIBUTE, codeRequired.otpToken());
                response.sendRedirect(request.getContextPath() + OneTimeCodeFilter.CODE_PAGE);
                return;
            }
            showError.onAuthenticationFailure(request, response, exception);
        };
    }

    @Bean
    SecurityFilterChain internalApi(HttpSecurity http, @Value("${identity.internal-key}") String internalKey)
            throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .addFilterBefore(new InternalKeyFilter(internalKey), UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(requests -> requests.requestMatchers("/error", "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll().anyRequest().authenticated())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .build();
    }
}
