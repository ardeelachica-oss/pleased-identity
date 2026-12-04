package com.pleased.identity.security;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

import org.springframework.core.io.ClassPathResource;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import jakarta.servlet.http.HttpSession;

@Controller
public class LoginPageController {

    private static final String LOGO_PATH = "static/assets/logo-universal.svg";

    // Inlined rather than an <img>: the logo's paths use currentColor, which only takes the page's brand colour inline.
    private final String logoSvg = readLogo();

    // The CSRF token is resolved here, before rendering: the page is large enough that the response is committed
    // before the form is reached, and a token created that late can no longer be stored in the session.
    @GetMapping("/login")
    String login(Model model, CsrfToken csrfToken) {
        return render("login", model, csrfToken);
    }

    @GetMapping(OneTimeCodeFilter.CODE_PAGE)
    String oneTimeCode(Model model, CsrfToken csrfToken, HttpSession session) {
        if (!OneTimeCodeFilter.isWaitingForCode(session)) {
            return "redirect:/login";
        }
        return render("login-code", model, csrfToken);
    }

    private String render(String page, Model model, CsrfToken csrfToken) {
        model.addAttribute("logoSvg", logoSvg);
        model.addAttribute("csrfParameter", csrfToken.getParameterName());
        model.addAttribute("csrfToken", csrfToken.getToken());
        return page;
    }

    private static String readLogo() {
        try {
            return new ClassPathResource(LOGO_PATH).getContentAsString(StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
