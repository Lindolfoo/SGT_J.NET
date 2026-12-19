package br.com.jnet.sgt.ordens.repositorio;

import br.com.jnet.sgt.ordens.dominio.Tecnico;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TecnicoRepository extends JpaRepository<Tecnico, Long> {
    Optional<Tecnico> findByUsuarioId(Long usuarioId);

    @EntityGraph(attributePaths = "usuario")
    List<Tecnico> findAllByOrderByNomeAsc();
}
