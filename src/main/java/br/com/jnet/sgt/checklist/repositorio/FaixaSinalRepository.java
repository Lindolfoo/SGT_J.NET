package br.com.jnet.sgt.checklist.repositorio;

import br.com.jnet.sgt.checklist.dominio.FaixaSinal;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FaixaSinalRepository extends JpaRepository<FaixaSinal, Short> {

    default FaixaSinal atual() {
        return findById(FaixaSinal.ID).orElseThrow(() -> new IllegalStateException("Faixa de sinal não configurada"));
    }
}
