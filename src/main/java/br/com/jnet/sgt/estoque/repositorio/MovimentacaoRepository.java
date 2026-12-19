package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.Movimentacao;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface MovimentacaoRepository extends JpaRepository<Movimentacao, Long>, JpaSpecificationExecutor<Movimentacao> {

    @Override
    @EntityGraph(attributePaths = {"tipoItem", "equipamento", "usuario", "origemTecnico", "origemCliente",
            "destinoTecnico", "destinoCliente", "ordemServico"})
    Page<Movimentacao> findAll(Specification<Movimentacao> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"tipoItem", "equipamento", "usuario", "origemTecnico", "origemCliente",
            "destinoTecnico", "destinoCliente", "ordemServico"})
    List<Movimentacao> findByEquipamentoNumeroSerieOrderByCriadoEmAscIdAsc(String numeroSerie);

    /**
     * Saldo de um material no almoxarifado recalculado a partir das movimentações
     * (entradas menos saídas). Serve para conferir o saldo guardado em saldo_material.
     */
    @Query("""
            select coalesce(sum(case when m.destinoLocal = br.com.jnet.sgt.estoque.dominio.Local.ALMOXARIFADO
                                     then m.quantidade else 0 end), 0)
                 - coalesce(sum(case when m.origemLocal = br.com.jnet.sgt.estoque.dominio.Local.ALMOXARIFADO
                                     then m.quantidade else 0 end), 0)
            from Movimentacao m
            where m.tipoItem.id = :tipoItemId and m.equipamento is null
            """)
    BigDecimal saldoCalculadoNoAlmoxarifado(Long tipoItemId);
}
