package com.vetsm.backend.security;

import java.io.IOException;

import jakarta.servlet.ServletException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private JwtAuthenticationFilter filter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void tokenValidoAutenticaAlUsuarioYContinuaLaCadena() throws Exception {
        MockHttpServletRequest request = requestWithToken();
        when(jwtUtil.validateToken("valid-token")).thenReturn(true);
        when(jwtUtil.extractUsername("valid-token")).thenReturn("tutor@example.com");
        when(jwtUtil.extractRole("valid-token")).thenReturn("ROLE_USER");

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
        });

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("tutor@example.com", authentication.getName());
        assertEquals("ROLE_USER", authentication.getAuthorities().iterator().next().getAuthority());
    }

    @Test
    void tokenInvalidoNoAutenticaAlUsuario() throws Exception {
        when(jwtUtil.validateToken("valid-token")).thenReturn(false);

        filter.doFilter(requestWithToken(), new MockHttpServletResponse(), (req, res) -> {
        });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, never()).extractUsername("valid-token");
    }

    @Test
    void rolNoPermitidoNoAutenticaAlUsuario() throws Exception {
        when(jwtUtil.validateToken("valid-token")).thenReturn(true);
        when(jwtUtil.extractUsername("valid-token")).thenReturn("tutor@example.com");
        when(jwtUtil.extractRole("valid-token")).thenReturn("ROLE_GUEST");

        filter.doFilter(requestWithToken(), new MockHttpServletResponse(), (req, res) -> {
        });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    @Test
    void omiteTokenSiElEncabezadoNoUsaBearer() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Basic credentials");

        filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {
        });

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, never()).validateToken("credentials");
    }

    @Test
    void conservaAutenticacionExistente() throws ServletException, IOException {
        var existingAuthentication = new UsernamePasswordAuthenticationToken("existing-user", null);
        SecurityContextHolder.getContext().setAuthentication(existingAuthentication);

        filter.doFilter(requestWithToken(), new MockHttpServletResponse(), (req, res) -> {
        });

        assertEquals(existingAuthentication, SecurityContextHolder.getContext().getAuthentication());
        verify(jwtUtil, never()).validateToken("valid-token");
    }

    private MockHttpServletRequest requestWithToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-token");
        return request;
    }
}
