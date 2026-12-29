
package com.arenapointhub.api.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.util.Base64;
import java.util.Date;

import javax.crypto.SecretKey;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import jakarta.servlet.ServletException;

import com.arenapointhub.api.security.AdministratorPrincipal;

class JwtAuthenticationFilterTest {

    private JwtService jwtService;
    private UserDetailsService userDetailsService;
    private JwtAuthenticationFilter filter;
    private AdministratorPrincipal userDetails;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();

        String secret = Base64.getEncoder().encodeToString(
                "ArenaPointHubTestSecretKeyForJwtTests123456".getBytes());

        jwtService = new JwtService(secret);
        userDetailsService = mock(UserDetailsService.class);
        filter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        userDetails = new AdministratorPrincipal(
                1L,
                "admin",
                "password",
                true);
    }

    @Test
    void shouldAuthenticateRequestWithValidToken()
            throws ServletException, IOException {

        String token = jwtService.generateToken("admin");
        when(userDetailsService.loadUserByUsername("admin"))
                .thenReturn(userDetails);

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertEquals(
                "admin",
                SecurityContextHolder.getContext()
                        .getAuthentication().getName());
        verify(userDetailsService).loadUserByUsername("admin");
        
        assertEquals(
                1L,
                ((AdministratorPrincipal) SecurityContextHolder.getContext()
                        .getAuthentication()
                        .getPrincipal()).id());
    }

    @Test
    void shouldNotAuthenticateRequestWithoutToken()
            throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }

    @Test
    void shouldNotAuthenticateRequestWithInvalidToken()
            throws ServletException, IOException {

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token-invalido");

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }
    
    @Test
    void shouldNotAuthenticateRequestWithExpiredToken()
            throws ServletException, IOException {

        String secret = Base64.getEncoder().encodeToString(
                "ArenaPointHubTestSecretKeyForJwtTests123456".getBytes());

        SecretKey secretKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(secret));

        Date now = new Date();

        String expiredToken = Jwts.builder()
                .subject("admin")
                .issuedAt(new Date(now.getTime() - 2000))
                .expiration(new Date(now.getTime() - 1000))
                .signWith(secretKey)
                .compact();

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + expiredToken);

        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, new MockFilterChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
    }
    
    @Test
    void shouldNotAuthenticateRequestWhenAdministratorDoesNotExist()
            throws ServletException, IOException {

        String token = jwtService.generateToken("admin");

        when(userDetailsService.loadUserByUsername("admin"))
                .thenThrow(new UsernameNotFoundException(
                        "Administrador não encontrado."));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer " + token);

        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());

        verify(userDetailsService).loadUserByUsername("admin");
    }
}
