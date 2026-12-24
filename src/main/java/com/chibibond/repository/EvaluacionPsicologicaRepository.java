package com.chibibond.repository;

import com.chibibond.model.EvaluacionPsicologica;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EvaluacionPsicologicaRepository extends JpaRepository<EvaluacionPsicologica, Long> {
    @org.springframework.data.jpa.repository.Query("""
        select distinct n.codigoCaso from EvaluacionPsicologica e join e.expediente n
        where n.codigoCaso in :codigos and e.profesional = n.psicologoAsignado
          and length(trim(e.evaluacion)) > 0 and length(trim(e.observaciones)) > 0
          and length(trim(e.recomendaciones)) > 0
          and not exists (select 1 from EvaluacionPsicologica nueva where nueva.revisionDe = e)
        """)
    java.util.Set<String> evaluados(@org.springframework.data.repository.query.Param("codigos") java.util.Collection<String> codigos);

    boolean existsByRevisionDeId(Long id);
    List<EvaluacionPsicologica> findByExpedienteCodigoCasoOrderByFechaDescIdDesc(String codigo);
}
