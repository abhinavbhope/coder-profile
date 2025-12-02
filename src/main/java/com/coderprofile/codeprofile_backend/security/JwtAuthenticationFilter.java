
package com.coderprofile.codeprofile_backend.security;

import com.coderprofile.codeprofile_backend.utils.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {

        String token = extractTokenFromCookie(request);

        if (token == null) {
            filterChain.doFilter(request, response);
            return;
        }

        try {
            if (SecurityContextHolder.getContext().getAuthentication() == null && jwtUtil.validateToken(token)) {
                Claims claims = jwtUtil.extractClaims(token);
                String userId = claims.getSubject();
                String email  = claims.get("email", String.class);

                if (userId != null && email != null) {
                    AuthUser principal = new AuthUser(userId.trim(), email.trim());
                    List<SimpleGrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USER"));
                    UsernamePasswordAuthenticationToken auth =
                            new UsernamePasswordAuthenticationToken(principal, null, authorities);
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                    log.debug("JWT authenticated user: {} ({})", email, userId);
                }
            }
        } catch (ExpiredJwtException ex) {
            log.warn("Expired JWT from IP: {}", request.getRemoteAddr());
        } catch (SignatureException ex) {
            log.error("Invalid JWT signature from IP: {}", request.getRemoteAddr());
        } catch (MalformedJwtException ex) {
            log.error("Malformed JWT from IP: {}", request.getRemoteAddr());
        } catch (Exception ex) {
            log.error("JWT validation failed from IP: {}: {}", request.getRemoteAddr(), ex.getMessage(), ex);
        }

        filterChain.doFilter(request, response);
    }

    private String extractTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() != null) {
            for (Cookie cookie : request.getCookies()) {
                if ("AUTH-TOKEN".equals(cookie.getName())) {
                    String token = cookie.getValue();
                    if (token != null && !token.isBlank()) {
                        return token.trim();
                    }
                }
            }
        }
        return null;
    }

    public record AuthUser(String id, String email) {}
}
