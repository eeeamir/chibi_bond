package com.senniaf.match.security;

import com.senniaf.match.model.SesionAcceso;
import com.senniaf.match.model.Usuario;
import com.senniaf.match.repository.SesionAccesoRepository;
import com.senniaf.match.service.SesionAccesoService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProteccionSesionTest {
    private final SesionAccesoRepository repo = mock(SesionAccesoRepository.class);
    private final SesionAccesoService sesiones = new SesionAccesoService(repo);

    @Test
    void autenticarYCerrarUsanElMismoHashYRespetanVencimientoYVerificacion() {
        Usuario usuario = new Usuario();
        usuario.setVerificado(true);
        String token = sesiones.crear(usuario);
        var captura = ArgumentCaptor.forClass(SesionAcceso.class);
        verify(repo).save(captura.capture());
        var sesion = captura.getValue();
        String hash = sesion.getTokenHash();
        assertTrue(hash.matches("[a-f0-9]{64}"));
        assertNotEquals(token, hash);
        when(repo.findByTokenHash(hash)).thenReturn(Optional.of(sesion));
        assertSame(usuario, sesiones.autenticar("Bearer " + token).orElseThrow());
        usuario.setVerificado(false);
        assertTrue(sesiones.autenticar("Bearer " + token).isEmpty());
        usuario.setVerificado(true);
        sesion.setExpira(LocalDateTime.now().minusMinutes(1));
        assertTrue(sesiones.autenticar("Bearer " + token).isEmpty());
        sesiones.cerrar("bearer " + token);
        verify(repo).deleteByTokenHash(hash);
    }

    @Test
    void formatoInvalidoNoConsultaNiEliminaSesiones() {
        for (String cabecera : new String[]{null, "", "Bearer ", "Basic " + "a".repeat(43),
                "Bearer " + "a".repeat(42), "Bearer " + "a".repeat(44), "Bearer " + "a".repeat(43) + "\n"}) {
            assertTrue(sesiones.autenticar(cabecera).isEmpty());
            sesiones.cerrar(cabecera);
        }
        verifyNoInteractions(repo);
    }

    @Test
    void rechazaCredencialesDuplicadasSinReflejarlas() throws Exception {
        var filtro = new ProteccionHttpFiltro(new LimiteIntentos());
        for (boolean combinadas : new boolean[]{true, false}) {
            var req = new MockHttpServletRequest("POST", "/api/auth/logout");
            req.setServletPath("/api/auth/logout");
            req.addHeader("Authorization", combinadas ? "Bearer uno, Bearer dos" : "Bearer uno");
            if (!combinadas) req.addHeader("Authorization", "Bearer dos");
            var res = new MockHttpServletResponse();
            filtro.doFilter(req, res, (peticion, respuesta) -> fail("No debe llegar al controlador"));
            assertEquals(400, res.getStatus());
            assertEquals("no-store", res.getHeader("Cache-Control"));
            assertFalse(res.getContentAsString().contains("Bearer"));
        }
    }
}
