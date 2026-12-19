package br.com.jnet.sgt.checklist.repositorio;

import br.com.jnet.sgt.checklist.dominio.ModeloChecklist;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ModeloChecklistRepository extends JpaRepository<ModeloChecklist, Long> {

    @EntityGraph(attributePaths = "itens")
    Optional<ModeloChecklist> findByTipoOrdem(TipoOrdem tipoOrdem);

    @EntityGraph(attributePaths = "itens")
    List<ModeloChecklist> findAllByOrderByTipoOrdemAsc();
}
