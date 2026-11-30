package com.scp.api.Repository;

import com.scp.api.Model.Scp;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepositoryScp extends JpaRepository<Scp, Integer> {

    @Query("select coalesce(sum(s.stock), 0) from Scp s where s.sitio.id = :sitioId and s.id <> :excluirId")
    Long sumarStockPorSitio(@Param("sitioId") Integer sitioId, @Param("excluirId") Integer excluirId);
}