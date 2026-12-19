package br.com.jnet.sgt.ordens.repositorio;

import br.com.jnet.sgt.ordens.dominio.Cliente;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClienteRepository extends JpaRepository<Cliente, Long> {
    Page<Cliente> findByNomeContainingIgnoreCase(String nome, Pageable pageable);
}
