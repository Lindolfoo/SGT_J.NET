package br.com.jnet.sgt.checklist.repositorio;

import br.com.jnet.sgt.checklist.dominio.AlertaSinal;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertaSinalRepository extends JpaRepository<AlertaSinal, Long> {

    @EntityGraph(attributePaths = {"ordem", "ordem.cliente", "ordem.tecnico", "lidoPor"})
    List<AlertaSinal> findByLidoEmIsNullOrderByCriadoEmDesc();

    @EntityGraph(attributePaths = {"ordem", "ordem.cliente", "ordem.tecnico", "lidoPor"})
    List<AlertaSinal> findAllByOrderByCriadoEmDesc();
}
