package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.TipoItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TipoItemRepository extends JpaRepository<TipoItem, Long> {
    boolean existsByNomeIgnoreCase(String nome);
    List<TipoItem> findAllByOrderByNomeAsc();
}
