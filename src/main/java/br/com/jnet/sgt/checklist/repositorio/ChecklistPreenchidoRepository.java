package br.com.jnet.sgt.checklist.repositorio;

import br.com.jnet.sgt.checklist.dominio.ChecklistPreenchido;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ChecklistPreenchidoRepository extends JpaRepository<ChecklistPreenchido, Long> {

    @EntityGraph(attributePaths = {"respostas", "preenchidoPor"})
    Optional<ChecklistPreenchido> findByOrdemId(Long ordemId);
}
