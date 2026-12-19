package br.com.jnet.sgt.ordens.repositorio;

import br.com.jnet.sgt.ordens.dominio.HistoricoStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface HistoricoStatusRepository extends JpaRepository<HistoricoStatus, Long> {
    @EntityGraph(attributePaths = "alteradoPor")
    List<HistoricoStatus> findByOrdemServicoIdOrderByAlteradoEmAscIdAsc(Long ordemId);
}
