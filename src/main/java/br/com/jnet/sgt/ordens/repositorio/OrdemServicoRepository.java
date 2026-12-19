package br.com.jnet.sgt.ordens.repositorio;

import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface OrdemServicoRepository extends JpaRepository<OrdemServico, Long>, JpaSpecificationExecutor<OrdemServico> {

    @Override
    @EntityGraph(attributePaths = {"cliente", "tecnico"})
    Page<OrdemServico> findAll(Specification<OrdemServico> spec, Pageable pageable);

    /** Agenda de um dia: ordens agendadas ou em andamento, por técnico e período. */
    @EntityGraph(attributePaths = {"cliente", "tecnico"})
    @Query("""
            select o from OrdemServico o
            where o.dataAgendada = :data
              and o.status in :status
              and (:tecnicoId is null or o.tecnico.id = :tecnicoId)
            order by o.tecnico.nome, o.periodo, o.id
            """)
    List<OrdemServico> agendaDoDia(LocalDate data, Long tecnicoId, Collection<StatusOrdem> status);
}
