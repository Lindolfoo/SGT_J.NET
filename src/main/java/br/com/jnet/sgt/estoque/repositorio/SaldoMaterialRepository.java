package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.SaldoMaterial;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SaldoMaterialRepository extends JpaRepository<SaldoMaterial, Long> {

    Optional<SaldoMaterial> findByTipoItemIdAndTecnicoIsNull(Long tipoItemId);

    Optional<SaldoMaterial> findByTipoItemIdAndTecnicoId(Long tipoItemId, Long tecnicoId);

    @EntityGraph(attributePaths = "tipoItem")
    List<SaldoMaterial> findByTecnicoId(Long tecnicoId);
}
