package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.Equipamento;
import br.com.jnet.sgt.estoque.dominio.EstadoEquipamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EquipamentoRepository extends JpaRepository<Equipamento, Long>, JpaSpecificationExecutor<Equipamento> {

    Optional<Equipamento> findByNumeroSerie(String numeroSerie);

    List<Equipamento> findByNumeroSerieIn(Collection<String> numerosSerie);

    @EntityGraph(attributePaths = {"tipoItem", "tecnico", "cliente"})
    List<Equipamento> findByTecnicoIdOrderByNumeroSerie(Long tecnicoId);

    @Override
    @EntityGraph(attributePaths = {"tipoItem", "tecnico", "cliente"})
    Page<Equipamento> findAll(Specification<Equipamento> spec, Pageable pageable);

    /** Quantidade de equipamentos por tipo e local, considerando só os que funcionam. */
    @Query("""
            select new br.com.jnet.sgt.estoque.repositorio.ContagemEquipamentos(e.tipoItem.id, e.local, count(e))
            from Equipamento e
            where e.estado = :estado
            group by e.tipoItem.id, e.local
            """)
    List<ContagemEquipamentos> contarPorTipoELocal(EstadoEquipamento estado);
}
