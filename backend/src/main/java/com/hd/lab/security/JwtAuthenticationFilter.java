package com.hd.lab.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.ArrayList;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final LoginUserService loginUserService;

    public JwtAuthenticationFilter(JwtService jwtService, LoginUserService loginUserService) {
        this.jwtService = jwtService;
        this.loginUserService = loginUserService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
        throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith(BEARER_PREFIX)
            && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = authorization.substring(BEARER_PREFIX.length());
            try {
                jwtService.isValid(token);
                String username = jwtService.getUsername(token);
                UserDetails userDetails = loginUserService.loadUserByUsername(username);
                boolean databaseAdmin=userDetails.getAuthorities().stream().anyMatch(a->"ROLE_ADMIN".equals(a.getAuthority()));
                boolean tokenAdmin=jwtService.getRoles(token).contains("ROLE_ADMIN");
                boolean faceVerified=jwtService.isFaceVerified(token);
                if((databaseAdmin||tokenAdmin)&&!faceVerified) {
                    SecurityContextHolder.clearContext();
                    filterChain.doFilter(request,response);
                    return;
                }
                java.util.List<GrantedAuthority> authorities=new ArrayList<>();
                authorities.addAll(userDetails.getAuthorities());
                if(databaseAdmin&&faceVerified) authorities.add(new SimpleGrantedAuthority("FACE_VERIFIED"));
                UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    userDetails, null, authorities);
                SecurityContextHolder.getContext().setAuthentication(authentication);
            } catch (RuntimeException ignored) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
