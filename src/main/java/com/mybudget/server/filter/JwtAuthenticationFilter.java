package com.mybudget.server.filter;

import java.io.IOException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import com.mybudget.server.util.AppUserDetails;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;
import com.mybudget.server.services.CustomUserDetailsService;

import com.mybudget.server.util.JwtUtil;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtUtil jwtUtil;
    private final CustomUserDetailsService userDetailsService;

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    public JwtAuthenticationFilter(JwtUtil jwtUtil, CustomUserDetailsService userDetailsService) {
        this.jwtUtil = jwtUtil;
        this.userDetailsService = userDetailsService;
    }


    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String jwt = null;

        // try to get the jwt from Authorization header
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken) && bearerToken.startsWith("Bearer")) {
            jwt = bearerToken.substring(7);
        }

        // Only the Authorization header: a cookie would be sent by the browser on requests
        // that another site starts (CSRF). The refresh cookie is read only by /api/auth/refresh.

        // if we have a jwt and the user is not authenticated
        if (jwt != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                // extract username from token
                String username = jwtUtil.extractUsername(jwt);

                // get user details from db
                UserDetails userDetails = userDetailsService.loadUserByUsername(username);

                // validate token and create valid authentication if token is valid
                if (jwtUtil.validateToken(jwt, userDetails)
                        && userDetails.isEnabled()
                        && !issuedBeforePasswordChange(jwt, userDetails)) {
                    UsernamePasswordAuthenticationToken authenticationToken = new UsernamePasswordAuthenticationToken(
                            userDetails, null, userDetails.getAuthorities()
                    );

                    // add request details for extra security
                    authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                    // set authentication back into security context
                    SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                }
            } catch (JwtException e) {
                logger.error("JWT validation failed.", e);
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            catch (UsernameNotFoundException e) {
                // the account was deleted: its other devices are signed out, not shown an error
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        }

        // continue to next filter chain
        filterChain.doFilter(request, response);
    }

    private boolean issuedBeforePasswordChange(String jwt, UserDetails userDetails) {
        if (!(userDetails instanceof AppUserDetails details) || details.getPasswordChangedAt() == null) {
            return false;
        }

        Instant issuedAt = jwtUtil.extractIssueAt(jwt).toInstant();
        return issuedAt.isBefore(details.getPasswordChangedAt().truncatedTo(ChronoUnit.SECONDS));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getServletPath();

        return PUBLIC_PATHS.contains(request.getServletPath());
    }


    private static final List<String> PUBLIC_PATHS = List.of(
            "/api/auth/login",
            "/api/auth/register",
            "/api/auth/activate",
            "/api/auth/forgot-password",
            "/api/auth/reset-password",
            // an expired access token may still be sent with these: they must not answer 401 here
            "/api/auth/refresh",
            "/api/auth/logout",
            "/api/auth/verify-device",
            "/api/auth/resend-device-code"
    );
}