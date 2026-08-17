package com.learning.employeemanagement.security.oauth;

import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The ID token that normally drives OIDC login never carries Auth0's custom
 * RBAC "permissions" claim - only the access token does, and only because
 * SecurityConfig's authorization request resolver explicitly asks for an
 * `audience`. This service independently decodes and validates that access
 * token (reusing the same JwtDecoder the resource-server side uses - same
 * issuer/JWKS/audience checks) and folds "permissions" into PERM_*
 * authorities on the session-scoped OidcUser.
 */
@Service
public class CustomOidcUserService extends OidcUserService {

    private final JwtDecoder jwtDecoder;

    public CustomOidcUserService(JwtDecoder jwtDecoder) {
        this.jwtDecoder = jwtDecoder;
    }

    @Override
    public OidcUser loadUser(OidcUserRequest userRequest) throws OAuth2AuthenticationException {
        OidcUser oidcUser = super.loadUser(userRequest);

        Set<GrantedAuthority> authorities = new HashSet<>(oidcUser.getAuthorities());
        try {
            Jwt accessTokenJwt = jwtDecoder.decode(userRequest.getAccessToken().getTokenValue());
            List<String> permissions = accessTokenJwt.getClaimAsStringList("permissions");
            if (permissions != null) {
                for (String permission : permissions) {
                    authorities.add(new SimpleGrantedAuthority("PERM_" + permission));
                }
            }
        } catch (Exception ex) {
            // Access token didn't validate against our issuer/audience (e.g. the
            // audience wasn't granted for this client) - fail closed on
            // permissions only; the login itself still succeeds.
        }

        return new DefaultOidcUser(authorities, oidcUser.getIdToken(), oidcUser.getUserInfo());
    }
}
