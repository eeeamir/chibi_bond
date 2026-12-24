package com.chibibond.repository;
public interface CombinacionExcluidaRepository extends org.springframework.data.jpa.repository.JpaRepository<com.chibibond.model.CombinacionExcluida,Long>{
 boolean existsByCodigoNinoAndCodigoFamilia(String n,String f);
}
