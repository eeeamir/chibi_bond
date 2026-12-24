package com.chibibond.service;

import com.chibibond.model.*;
import com.chibibond.repository.*;
import java.time.*;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VisitaDomiciliariaServiceTest {
    private final Vinculacion caso = new Vinculacion();
    private final LocalDate dia = LocalDate.now(TiemposVinculacion.PANAMA).minusDays(1);
    private final LocalDateTime inicio = dia.atTime(17,37,29).atZone(TiemposVinculacion.PANAMA)
        .withZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime();

    @Test void noContarUnaVisitaPreviaALaHoraDeInicio() {
        caso.setEstado(Vinculacion.Estado.RESPUESTA_ACEPTADA);
        caso.setFechaInicioConvivencia(dia);
        caso.setFechaRegistroAutorizacion(inicio);
        caso.setFechaRegistroInicio(inicio);
        var social = new Usuario();
        social.setRol("TRABAJADOR_SOCIAL");
        social.setIdentificador("TS-001");
        var acceso = mock(SeguimientoVinculacionService.class);
        var vinculaciones = mock(VinculacionService.class);
        var visitas = mock(VisitaDomiciliariaRepository.class);
        when(acceso.autorizada(1L,social,true)).thenReturn(caso);
        when(vinculaciones.reportable(caso)).thenReturn(true);
        var servicio = new VisitaDomiciliariaService(acceso,vinculaciones,
            mock(InterrupcionConvivenciaRepository.class),visitas,mock(EventoVisitaDomiciliariaRepository.class));
        var solicitud = new VisitaDomiciliariaService.Solicitud(dia,LocalTime.of(15,0),
            LocalTime.of(16,0),UUID.randomUUID(),null,null);
        var error = assertThrows(IllegalArgumentException.class,()->servicio.registrar(1L,social,solicitud));
        assertTrue(error.getMessage().contains("17:37"));
        verify(visitas,never()).save(any());
    }

    @Test void unaCargaHistoricaNoInventaUnaHoraDeInicio() {
        caso.setFechaInicioConvivencia(dia.minusDays(1));
        caso.setFechaRegistroInicio(inicio);
        caso.setFechaRegistroAutorizacion(inicio);
        assertNull(VisitaDomiciliariaService.horaMinima(caso));
        caso.setFechaInicioConvivencia(dia);
        caso.setFechaRegistroAutorizacion(inicio.minusHours(1));
        assertNull(VisitaDomiciliariaService.horaMinima(caso));
    }
}
