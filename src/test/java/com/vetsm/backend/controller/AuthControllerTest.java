package com.vetsm.backend.controller;

import java.util.Optional;

import com.vetsm.backend.dto.LoginRequest;
import com.vetsm.backend.dto.RegisterRequest;
import com.vetsm.backend.model.Rol;
import com.vetsm.backend.model.Usuario;
import com.vetsm.backend.repository.UsuarioRepository;
import com.vetsm.backend.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthController authController;

    @Test
    void loginNormalizaElCorreoYDevuelveLosCamposEsperadosPorElFrontend() {
        Usuario usuario = Usuario.builder()
                .email("tutor@vetsm.cl")
                .nombre("Tutor")
                .password("hash")
                .rol(Rol.ROLE_USER)
                .build();
        LoginRequest request = new LoginRequest();
        request.setEmail(" Tutor@VetSM.cl ");
        request.setPassword("password-seguro");
        when(usuarioRepository.findByEmail("tutor@vetsm.cl")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("password-seguro", "hash")).thenReturn(true);
        when(jwtUtil.generateToken("tutor@vetsm.cl", "ROLE_USER")).thenReturn("jwt-test");

        var response = authController.login(request);

        assertEquals("jwt-test", response.token());
        assertEquals("Bearer", response.tokenType());
        assertEquals("tutor@vetsm.cl", response.email());
        assertEquals("Tutor", response.nombre());
        assertEquals(Rol.ROLE_USER, response.rol());
        verify(usuarioRepository).findByEmail("tutor@vetsm.cl");
    }

    @Test
    void loginRechazaCredencialesIncorrectas() {
        LoginRequest request = new LoginRequest();
        request.setEmail("tutor@vetsm.cl");
        request.setPassword("incorrecta");
        Usuario usuario = Usuario.builder().password("hash").build();
        when(usuarioRepository.findByEmail("tutor@vetsm.cl")).thenReturn(Optional.of(usuario));
        when(passwordEncoder.matches("incorrecta", "hash")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authController.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }

    @Test
    void registerNormalizaCorreoYGuardaUsuarioConRolEstandar() {
        RegisterRequest request = new RegisterRequest();
        request.setNombre(" Tutor ");
        request.setEmail(" Tutor@VetSM.cl ");
        request.setPassword("password-seguro");
        when(usuarioRepository.existsByEmail("tutor@vetsm.cl")).thenReturn(false);
        when(passwordEncoder.encode("password-seguro")).thenReturn("hash");
        when(usuarioRepository.save(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(jwtUtil.generateToken("tutor@vetsm.cl", "ROLE_USER")).thenReturn("jwt-test");

        var response = authController.register(request);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals("jwt-test", response.getBody().token());
        assertEquals("tutor@vetsm.cl", response.getBody().email());
        assertEquals("Tutor", response.getBody().nombre());
        assertEquals(Rol.ROLE_USER, response.getBody().rol());
        verify(usuarioRepository).existsByEmail("tutor@vetsm.cl");
        verify(usuarioRepository).save(argThat(usuario ->
                usuario.getNombre().equals("Tutor")
                        && usuario.getEmail().equals("tutor@vetsm.cl")
                        && usuario.getPassword().equals("hash")
                        && usuario.getRol() == Rol.ROLE_USER));
    }

    @Test
    void registerRechazaUnCorreoYaRegistrado() {
        RegisterRequest request = new RegisterRequest();
        request.setNombre("Tutor");
        request.setEmail("tutor@vetsm.cl");
        request.setPassword("password-seguro");
        when(usuarioRepository.existsByEmail("tutor@vetsm.cl")).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authController.register(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void loginRechazaUnCorreoQueNoExiste() {
        LoginRequest request = new LoginRequest();
        request.setEmail("tutor@vetsm.cl");
        request.setPassword("password-seguro");
        when(usuarioRepository.findByEmail("tutor@vetsm.cl")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authController.login(request));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
    }
}
