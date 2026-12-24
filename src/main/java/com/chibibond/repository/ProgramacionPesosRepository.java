package com.chibibond.repository;
import com.chibibond.model.ProgramacionPesos;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.*;
public interface ProgramacionPesosRepository extends JpaRepository<ProgramacionPesos,Long>{
 Optional<ProgramacionPesos> findFirstByEstadoOrderByIdAsc(String estado);
}
