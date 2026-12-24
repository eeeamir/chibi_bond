package com.chibibond.repository;

import com.chibibond.model.EventoCaso;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventoCasoRepository extends JpaRepository<EventoCaso, Long> {
    List<EventoCaso> findByCodigoCasoOrderByFechaAsc(String codigoCaso);
}
