package com.vetsm.backend.controller;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import com.vetsm.backend.dto.CitaRequest;
import com.vetsm.backend.model.Cita;
import com.vetsm.backend.model.Mascota;
import com.vetsm.backend.model.Usuario;
import com.vetsm.backend.repository.CitaRepository;
import com.vetsm.backend.repository.MascotaRepository;
import com.vetsm.backend.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CitaControllerTest {

    @Mock
    private CitaRepository citaRepository;

    @Mock
    private MascotaRepository mascotaRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private Authentication authentication;

    @InjectMocks
    private CitaController citaController;

    @Test
    void crearCitaAsociaMascotaPropiaYUsuarioAutenticado() {
        String email = "tutor@example.com";
        Usuario usuario = Usuario.builder().email(email).build();
        Mascota mascota = Mascota.builder().id(7L).nombre("Luna").usuario(usuario).build();
        CitaRequest request = new CitaRequest();
        request.setMascotaId(7L);
        request.setFecha(LocalDate.of(2030, 1, 15));
        request.setHora(LocalTime.of(10, 30));
        request.setMotivo("Control");
        when(authentication.getName()).thenReturn(email);
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.of(usuario));
        when(mascotaRepository.findByIdAndUsuarioEmail(7L, email)).thenReturn(Optional.of(mascota));
        when(citaRepository.save(any(Cita.class))).thenAnswer(invocation -> invocation.getArgument(0));

        var response = citaController.crear(request, authentication);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertEquals(request.getFecha(), response.getBody().getFecha());
        assertEquals(request.getHora(), response.getBody().getHora());
        assertEquals(request.getMotivo(), response.getBody().getMotivo());
        assertSame(mascota, response.getBody().getMascota());
        assertSame(usuario, response.getBody().getUsuario());
        verify(citaRepository).save(response.getBody());
    }

    @Test
    void listarYObtenerCitasDelUsuarioAutenticado() {
        String email = "tutor@example.com";
        Cita cita = Cita.builder().id(5L).motivo("Control").build();
        when(authentication.getName()).thenReturn(email);
        when(citaRepository.findAllByUsuarioEmail(email)).thenReturn(List.of(cita));
        when(citaRepository.findByIdAndUsuarioEmail(5L, email)).thenReturn(Optional.of(cita));

        assertEquals(List.of(cita), citaController.listar(authentication));
        assertSame(cita, citaController.obtener(5L, authentication));
    }

    @Test
    void actualizarCitaPropiaCambiaDatosYMascota() {
        String email = "tutor@example.com";
        Usuario usuario = Usuario.builder().email(email).build();
        Mascota mascota = Mascota.builder().id(7L).usuario(usuario).build();
        Cita cita = Cita.builder().id(5L).motivo("Original").build();
        CitaRequest request = new CitaRequest();
        request.setMascotaId(7L);
        request.setFecha(LocalDate.of(2030, 2, 20));
        request.setHora(LocalTime.of(11, 45));
        request.setMotivo("Vacunación");
        when(authentication.getName()).thenReturn(email);
        when(citaRepository.findByIdAndUsuarioEmail(5L, email)).thenReturn(Optional.of(cita));
        when(mascotaRepository.findByIdAndUsuarioEmail(7L, email)).thenReturn(Optional.of(mascota));
        when(citaRepository.save(cita)).thenReturn(cita);

        Cita response = citaController.actualizar(5L, request, authentication);

        assertSame(cita, response);
        assertEquals(request.getFecha(), response.getFecha());
        assertEquals(request.getHora(), response.getHora());
        assertEquals(request.getMotivo(), response.getMotivo());
        assertSame(mascota, response.getMascota());
        verify(citaRepository).save(cita);
    }

    @Test
    void eliminarCitaPropiaDevuelveNoContent() {
        String email = "tutor@example.com";
        Cita cita = Cita.builder().id(5L).build();
        when(authentication.getName()).thenReturn(email);
        when(citaRepository.findByIdAndUsuarioEmail(5L, email)).thenReturn(Optional.of(cita));

        var response = citaController.eliminar(5L, authentication);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(citaRepository).delete(cita);
    }

    @Test
    void crearCitaSinUsuarioRegistradoRespondeNoAutorizado() {
        String email = "missing@example.com";
        when(authentication.getName()).thenReturn(email);
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> citaController.crear(new CitaRequest(), authentication));

        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatusCode());
        verify(citaRepository, never()).save(any());
    }

    @Test
    void crearCitaConMascotaAjenaRespondeNoEncontrado() {
        String email = "tutor@example.com";
        Usuario usuario = Usuario.builder().email(email).build();
        CitaRequest request = new CitaRequest();
        request.setMascotaId(99L);
        when(authentication.getName()).thenReturn(email);
        when(usuarioRepository.findByEmail(email)).thenReturn(Optional.of(usuario));
        when(mascotaRepository.findByIdAndUsuarioEmail(99L, email)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> citaController.crear(request, authentication));

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(citaRepository, never()).save(any());
    }
}
