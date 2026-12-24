package com.chibibond.repository;

import com.chibibond.model.EventoSeguimientoVinculacion;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Collection;
import java.util.List;

public interface EventoSeguimientoVinculacionRepository extends JpaRepository<EventoSeguimientoVinculacion, Long> {
    List<EventoSeguimientoVinculacion> findByVinculacionIdAndRolInOrderByFechaDescIdDesc(Long vinculacionId, Collection<String> roles);
}
