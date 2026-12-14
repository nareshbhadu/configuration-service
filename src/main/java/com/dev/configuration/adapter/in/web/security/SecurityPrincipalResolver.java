package com.dev.configuration.adapter.in.web.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class SecurityPrincipalResolver {

    private static final String ANONYMOUS = "anonymous";

    private final String principalClaim;

    public SecurityPrincipalResolver(
            @Value("${app.security.jwt.principal-claim:sub}") String principalClaim
    ) {
        this.principalClaim = (principalClaim == null || principalClaim.isBlank()) ? "sub" : principalClaim;
    }

    public String resolveCurrentPrincipal() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String principal = extractPrincipal(authentication);
        if (principal == null || principal.isBlank()) {
            throw new IllegalStateException("Unable to resolve authenticated principal");
        }
        return principal;
    }

    public String resolvePrincipalOrAnonymous() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String principal = extractPrincipal(authentication);
        return (principal == null || principal.isBlank()) ? ANONYMOUS : principal;
    }

    private String extractPrincipal(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return null;
        }
        if (authentication.getPrincipal() instanceof Jwt jwt) {
            String claimValue = jwt.getClaimAsString(principalClaim);
            if (claimValue != null && !claimValue.isBlank()) {
                return claimValue;
            }
        }
        return authentication.getName();
    }
}
