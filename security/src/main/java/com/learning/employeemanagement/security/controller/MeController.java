package com.learning.employeemanagement.security.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The frontend's APP_INITIALIZER calls this on every page load to decide
 * whether to render the app or redirect straight to Auth0 - see
 * frontend/src/app/services/auth.service.ts.
 */
@RestController
public class MeController {

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal OidcUser principal) {
        Map<String, Object> body = new LinkedHashMap<>();
        if (principal == null) {
            body.put("authenticated", false);
            return body;
        }
        body.put("authenticated", true);
        body.put("subject", principal.getSubject());
        body.put("name", principal.getFullName());
        body.put("email", principal.getEmail());
        body.put("picture", principal.getPicture());
        return body;
    }
}
