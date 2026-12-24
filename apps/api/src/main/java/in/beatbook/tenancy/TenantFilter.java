package in.beatbook.tenancy;

import java.io.IOException;
import java.util.UUID;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Takes the organisation from the signed token. It is never read from the URL or
 * the request body, where a caller could change it.
 */
public class TenantFilter extends OncePerRequestFilter {

    public static final String ORG_CLAIM = "org";

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken login) {
            UUID orgId = UUID.fromString(login.getToken().getClaimAsString(ORG_CLAIM));
            try (var ignored = TenantContext.enter(orgId)) {
                chain.doFilter(request, response);
            }
        } else {
            chain.doFilter(request, response);
        }
    }
}
