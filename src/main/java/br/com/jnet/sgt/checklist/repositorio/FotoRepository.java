package br.com.jnet.sgt.checklist.repositorio;

import br.com.jnet.sgt.checklist.dominio.Foto;
import br.com.jnet.sgt.checklist.dominio.TipoFoto;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface FotoRepository extends JpaRepository<Foto, Long> {

    @EntityGraph(attributePaths = "enviadoPor")
    List<Foto> findByOrdemIdOrderByCriadoEmAscIdAsc(Long ordemId);

    Optional<Foto> findByIdAndOrdemId(Long id, Long ordemId);

    long countByOrdemId(Long ordemId);

    long countByOrdemIdAndTipoNot(Long ordemId, TipoFoto tipo);
}
