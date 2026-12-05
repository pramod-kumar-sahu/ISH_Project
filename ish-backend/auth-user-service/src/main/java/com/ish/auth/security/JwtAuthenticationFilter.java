package com.ish.auth.security;

import com.ish.common.security.jwt.JwtTokenClaims;
import com.ish.common.security.jwt.JwtTokenProvider;
import com.ish.common.security.revocation.TokenRevocationStore;
import com.ish.common.security.util.IshUserPrincipal;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Validates JWT Bearer access tokens and checks the JTI revocation store on each request.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final TokenRevocationStore tokenRevocationStore;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.startsWith(BEARER_PREFIX)) {
            String token = header.substring(BEARER_PREFIX.length()).trim();
            try {
                JwtTokenClaims claims = jwtTokenProvider.parseAndValidate(token);
                if (JwtTokenProvider.TOKEN_TYPE_ACCESS.equals(claims.getTokenType())
                        && !tokenRevocationStore.isTokenRevoked(claims.getJti())) {

                    List<GrantedAuthority> authorities = new ArrayList<>();
                    if (claims.getRoles() != null) {
                        claims.getRoles().forEach(role -> authorities.add(new SimpleGrantedAuthority(role)));
                    }
                    if (claims.getPermissions() != null) {
                        claims.getPermissions().forEach(perm -> authorities.add(new SimpleGrantedAuthority(perm)));
                    }

                    IshUserPrincipal principal = new IshUserPrincipal(
                            claims.getUserUuid(), claims.getUsername(), claims.getEmail());

                    UsernamePasswordAuthenticationToken authentication =
                            new UsernamePasswordAuthenticationToken(principal, null, authorities);
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (JwtException | IllegalArgumentException ex) {
                log.debug("Rejected invalid JWT on URI [{}]: {}", request.getRequestURI(), ex.getMessage());
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
