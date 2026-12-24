package com.chibibond.service;

import com.chibibond.dto.PerfilNinoRequest;
import com.chibibond.dto.PerfilNinoResponse;
import com.chibibond.model.PerfilNino;
import com.chibibond.model.enums.Alergia;
import com.chibibond.model.enums.AreaHabilidad;
import com.chibibond.model.enums.CondicionSalud;
import com.chibibond.model.enums.Interes;
import com.chibibond.model.enums.NivelEscolar;
import com.chibibond.model.enums.RasgoPersonalidad;
import com.chibibond.model.enums.RendimientoAcademico;
import com.chibibond.model.enums.RespuestaSiNoNoSabe;
import com.chibibond.model.enums.SiNo;
import com.chibibond.repository.PerfilNinoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

import static org.junit.jupiter.api.Assertions.assertFalse;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PerfilNinoServiceTest {

    private PerfilNinoService service;

    @Test
    void exigeProfesionalVerificado() {
        var solicitud = perfilCompletoSinCondicionesMedicas();
        for (String id : List.of("", "NO-EXISTE")) {
            solicitud.setPsicologoAsignado(id);
            org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> service.registrarPerfil(solicitud,"TS-001"));
        }
    }

    @Test
    void asignacionAnteriorSoloPorResponsableYUnaVez() {
        var repo=mock(PerfilNinoRepository.class);
        var perfil=new PerfilNino();
        perfil.setTrabajadorSocialAsignado("TS-001");
        when(repo.bloquear("NNA-001")).thenReturn(java.util.Optional.of(perfil));
        org.springframework.test.util.ReflectionTestUtils.setField(service,"repositorio",repo);
        org.junit.jupiter.api.Assertions.assertThrows(com.chibibond.security.RolNoAutorizadoException.class,
            () -> service.asignarPsicologo("NNA-001","TS-002","PS-014"));
        service.asignarPsicologo("NNA-001","TS-001","PS-014");
        assertEquals("PS-014",perfil.getPsicologoAsignado());
        org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
            () -> service.asignarPsicologo("NNA-001","TS-001","PS-014"));
    }

    @Test
    void adopcionConservaExpedienteSinNuevasEdiciones() {
        var repo=mock(PerfilNinoRepository.class);
        var perfil=new PerfilNino();
        perfil.setTrabajadorSocialAsignado("TS-001");
        perfil.setPsicologoAsignado("PS-014");
        perfil.setCierrePorAdopcion(true);
        when(repo.bloquear("NNA-001")).thenReturn(java.util.Optional.of(perfil));
        org.springframework.test.util.ReflectionTestUtils.setField(service,"repositorio",repo);
        assertThrows(IllegalStateException.class, () -> service.actualizar("NNA-001","TS-001",perfilCompletoSinCondicionesMedicas()));
        assertThrows(IllegalStateException.class, () -> service.registrarEvaluacion("NNA-001","PS-014","PSICOLOGO",null));
        assertThrows(IllegalStateException.class, () -> service.corregirEvaluacion("NNA-001",1L,"PS-014","PSICOLOGO",null));
        verify(repo,never()).save(any());
    }

    @BeforeEach
    void setUp() {
        PerfilNinoRepository repo = mock(PerfilNinoRepository.class);
        when(repo.count()).thenReturn(0L);
        when(repo.save(any(PerfilNino.class))).thenAnswer(i -> i.getArgument(0));
        service = new PerfilNinoService(repo);
        var usuarios = mock(com.chibibond.repository.UsuarioRepository.class);
        var ps = new com.chibibond.model.Usuario();
        ps.setRol("PSICOLOGO");
        ps.setIdentificador("PS-014");
        ps.setVerificado(true);
        org.mockito.Mockito.when(usuarios.findByIdentificador("PS-014")).thenReturn(java.util.Optional.of(ps));
        org.springframework.test.util.ReflectionTestUtils.setField(service, "usuarios", usuarios);
    }

    @Test
    void registraUnPerfilCompletoYDevuelveCodigoDeCaso() {
        PerfilNinoRequest request = perfilCompletoSinCondicionesMedicas();

        PerfilNinoResponse response = service.registrarPerfil(request, "trabajador-social-1");

        assertEquals("NNA-001", response.getCodigoCaso());
        assertEquals("Perfil registrado. Falta la evaluación psicológica para analizar la compatibilidad", response.getMensaje());
        assertTrue(response.isPerfilCompleto());
        assertFalse(response.isAlertaMedica());
    }

    @Test
    void generaCodigosDeCasoSecuencialesParaCadaPerfil() {
        PerfilNinoRequest request = perfilCompletoSinCondicionesMedicas();
        PerfilNinoRepository repo = mock(PerfilNinoRepository.class);
        when(repo.count()).thenReturn(0L, 1L);
        when(repo.save(any(PerfilNino.class))).thenAnswer(i -> i.getArgument(0));
        service = new PerfilNinoService(repo);
        var usuarios = mock(com.chibibond.repository.UsuarioRepository.class);
        var ps = new com.chibibond.model.Usuario();
        ps.setRol("PSICOLOGO");
        ps.setIdentificador("PS-014");
        ps.setVerificado(true);
        org.mockito.Mockito.when(usuarios.findByIdentificador("PS-014")).thenReturn(java.util.Optional.of(ps));
        org.springframework.test.util.ReflectionTestUtils.setField(service, "usuarios", usuarios);

        PerfilNinoResponse primero = service.registrarPerfil(request, "trabajador-social-1");
        PerfilNinoResponse segundo = service.registrarPerfil(request, "trabajador-social-1");

        assertEquals("NNA-001", primero.getCodigoCaso());
        assertEquals("NNA-002", segundo.getCodigoCaso());
    }

    @Test
    void rechazaPerfilConEscolaridadIncoherenteSinPersistir() {
        PerfilNinoRequest request = new PerfilNinoRequest();
        request.setEdad(8);
        request.setNivelEscolar(NivelEscolar.PRIMARIA);
        // La escolaridad declarada requiere una valoración de rendimiento coherente.
        assertThrows(IllegalArgumentException.class, () -> service.registrarPerfil(request, "trabajador-social-1"));
    }

    @Test
    void marcaAlertaMedicaCuandoDeclaraUnaAlergia() {
        PerfilNinoRequest request = perfilCompletoSinCondicionesMedicas();
        request.setAlergias(List.of(Alergia.ALIMENTARIA));
        request.setAlergiasDetalle("Alergia al maní");

        PerfilNinoResponse response = service.registrarPerfil(request, "trabajador-social-1");

        assertTrue(response.isAlertaMedica());
        assertTrue(response.getMensaje().contains("atención"));
    }

    @Test
    void marcaAlertaMedicaCuandoEsIntoleranteALaLactosa() {
        PerfilNinoRequest request = perfilCompletoSinCondicionesMedicas();
        request.setIntoleranciaLactosa(RespuestaSiNoNoSabe.SI);

        PerfilNinoResponse response = service.registrarPerfil(request, "trabajador-social-1");

        assertTrue(response.isAlertaMedica());
    }

    @Test
    void noMarcaAlertaMedicaCuandoTodoEstaEnNingunaConocida() {
        PerfilNinoRequest request = perfilCompletoSinCondicionesMedicas();

        PerfilNinoResponse response = service.registrarPerfil(request, "trabajador-social-1");

        assertFalse(response.isAlertaMedica());
    }

    private PerfilNinoRequest perfilCompletoSinCondicionesMedicas() {
        PerfilNinoRequest request = new PerfilNinoRequest();
        request.setPsicologoAsignado("PS-014");
        request.setEdad(10);
        request.setNivelEscolar(NivelEscolar.PRIMARIA);
        request.setGradoEscolar("5to grado");
        request.setRendimientoAcademico(RendimientoAcademico.BUENO);
        request.setHabilidades(List.of(AreaHabilidad.MATEMATICAS, AreaHabilidad.ARTE));
        request.setGustos(List.of(Interes.DEPORTES, Interes.VIDEOJUEGOS));
        request.setPersonalidad(List.of(RasgoPersonalidad.RESERVADO, RasgoPersonalidad.SOCIABLE));
        request.setAlergias(List.of(Alergia.NINGUNA_CONOCIDA));
        request.setIntoleranciaLactosa(RespuestaSiNoNoSabe.NO);
        request.setCondicionesSalud(List.of(CondicionSalud.NINGUNA_CONOCIDA));
        request.setNecesidadesApoyo("Apoyo educativo en lectura");
        request.setTieneHermanos(SiNo.SI);
        request.setCantidadHermanos(1);
        request.setHermanosDetalle("Tiene una hermana de 7 años");
        return request;
    }
}
