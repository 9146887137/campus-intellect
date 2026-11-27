package com.smartcampus.campusIntellect.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class JwtTokenFilter extends OncePerRequestFilter {

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    @Autowired
    private UserDetailsService userDetailsService;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String method = request.getMethod();
        if ("OPTIONS".equalsIgnoreCase(method)) {
            return true;
        }
        String path = request.getRequestURI();
        return shouldSkipFilter(path);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        try {
            String jwt = getJwtFromRequest(request);

            if (StringUtils.hasText(jwt)) {
                if (jwtTokenProvider.validateToken(jwt)) {
                    String username = jwtTokenProvider.getUsernameFromToken(jwt);
                    
                    try {
                        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
                        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                                userDetails, null, userDetails.getAuthorities());
                        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                        SecurityContextHolder.getContext().setAuthentication(authentication);
                    } catch (Exception e) {
                        logger.error("User not found or error loading user: " + username, e);
                    }
                } else {
                    logger.warn("Invalid JWT token for request: " + request.getRequestURI());
                }
            }
        } catch (Exception ex) {
            logger.error("Could not set user authentication in security context", ex);
        }

        filterChain.doFilter(request, response);
    }

    private boolean shouldSkipFilter(String path) {
        if (path == null) {
            return false;
        }
        
        if (path.contains("/auth/") || path.endsWith("/auth")) {
            return true;
        }
        
        // Skip institution registration and list endpoints
        if (path.contains("/institution/register") || path.endsWith("/institution/register")) {
            return true;
        }
        if (path.contains("/institution/list") || path.endsWith("/institution/list")) {
            return true;
        }

        String normalizedPath = path;
        if (path.contains("/campusIntellect/")) {
            normalizedPath = path.substring(path.indexOf("/campusIntellect/") + "/campusIntellect".length());
        } else if (path.startsWith("/campusIntellect")) {
            normalizedPath = path.substring("/campusIntellect".length());
        }
        
        return normalizedPath.startsWith("/auth/") ||
               normalizedPath.equals("/auth") ||
               normalizedPath.startsWith("/institution/register") ||
               normalizedPath.startsWith("/institution/list") ||
               normalizedPath.startsWith("/swagger-ui") ||
               normalizedPath.startsWith("/v3/api-docs");
    }

    private String getJwtFromRequest(HttpServletRequest request) {
        String bearerToken = request.getHeader("Authorization");
        if (StringUtils.hasText(bearerToken)) {
            String token = bearerToken;
            while (token.startsWith("Bearer ")) {
                token = token.substring(7);
            }
            if (StringUtils.hasText(token)) {
                return token;
            }
        }
        return null;
    }
}

