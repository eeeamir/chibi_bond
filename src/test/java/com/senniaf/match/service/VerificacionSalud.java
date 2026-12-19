package com.senniaf.match.service;

import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

final class VerificacionSalud {
    private VerificacionSalud() {}

    // En la regla 8, no tener necesidades y cubrirlas todas pueden dar el mismo puntaje.
    static void sinNecesidades(Map<?, ?> resultado) {
        var evidencia = (Map<?, ?>) resultado.get("evidenciasCompatibilidad");
        var analisis = (AnalizadorTextoCompatibilidad.Analisis) evidencia.get("necesidades");
        assertEquals(List.of(), analisis.necesidadesSalud());
        assertEquals("EVALUADO", ((Map<?, ?>) resultado.get("estadosFactores")).get("salud"));
        var salud = (List<?>) ((Map<?, ?>) resultado.get("f")).get("salud");
        assertEquals(35, salud.get(0));
        assertTrue(salud.get(1).toString().contains("no presenta condiciones de salud conocidas"));
    }
}
