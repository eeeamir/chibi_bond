package com.chibibond.service;

import com.chibibond.model.PerfilFamilia;
import com.chibibond.model.PerfilNino;
import com.chibibond.repository.DecisionComiteRepository;
import com.chibibond.repository.PerfilFamiliaRepository;
import com.chibibond.repository.PerfilNinoRepository;
import com.chibibond.repository.PesosScoringRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ScoringReevaluacionServiceTest {

    @Test
    void solicitudDelComiteMarcaPendienteSinSumarUnaReevaluacionCompletada() {
        PerfilNinoRepository ninos = mock(PerfilNinoRepository.class);
        PerfilFamiliaRepository familias = mock(PerfilFamiliaRepository.class);
        DecisionComiteRepository decisiones = mock(DecisionComiteRepository.class);
        PesosScoringRepository pesos = mock(PesosScoringRepository.class);

        PerfilNino nino = new PerfilNino();
        nino.setCodigoCaso("NINO-001");
        nino.setPerfilCompleto(true);
        PerfilFamilia familia = new PerfilFamilia();
        familia.setCodigoCaso("FAM-001");
        familia.setPerfilCompleto(true);
        when(ninos.bloquear("NINO-001")).thenReturn(Optional.of(nino));
        when(familias.bloquear("FAM-001")).thenReturn(Optional.of(familia));

        ScoringService servicio = spy(new ScoringService(ninos, familias, decisiones, pesos));
        var informes = mock(com.chibibond.repository.EvaluacionPsicologicaRepository.class);
        when(informes.evaluados(java.util.List.of("NINO-001"))).thenReturn(java.util.Set.of("NINO-001"));
        org.springframework.test.util.ReflectionTestUtils.setField(servicio,"evaluaciones",informes);
        Map<String, Object> resultado = servicio.decidir("NINO-001", "FAM-001", "REEVALUACION",
                "Se necesita una entrevista familiar actualizada", "CM-001");

        assertTrue(familia.isReevaluacionPendiente());
        assertEquals(0, familia.getNumeroReevaluaciones());
        assertEquals(0, resultado.get("numeroReevaluaciones"));
        assertEquals(false, resultado.get("alertaRevisionTecnica"));
        verify(familias).save(familia);
        verify(decisiones).save(argThat(d -> d.getContextoScoring().contains("sinCalculo")));
        verify(servicio, never()).candidato(any(), any(), any());
    }
    @Test void solicitudSinCalculoNoReinterpretaPuntajesHistoricos() {
        var decisiones=mock(DecisionComiteRepository.class);
        var servicio=new ScoringService(mock(PerfilNinoRepository.class),mock(PerfilFamiliaRepository.class),decisiones,mock(PesosScoringRepository.class));
        var antigua=new com.chibibond.model.DecisionComite();antigua.setDecision("REEVALUACION");antigua.setPuntaje(42);
        var nueva=new com.chibibond.model.DecisionComite();nueva.setDecision("REEVALUACION");nueva.setPuntaje(0);nueva.setContextoScoring("{\"tipo\":\"SOLICITUD_REEVALUACION\",\"sinCalculo\":true}");
        when(decisiones.findByCodigoNinoOrderByFechaAsc("N-1")).thenReturn(java.util.List.of(antigua,nueva));
        var historial=servicio.historial("N-1");assertEquals(42,historial.get(0).get("puntaje"));
        assertEquals(false,historial.get(0).get("sinCalculo"));assertNull(historial.get(1).get("puntaje"));
        assertEquals(true,historial.get(1).get("sinCalculo"));assertNull(historial.get(1).get("contextoScoring"));
    }
}
