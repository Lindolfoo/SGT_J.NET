package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.Equipamento;
import br.com.jnet.sgt.estoque.dto.FiltroEquipamentos;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class EquipamentoSpecs {

    private EquipamentoSpecs() {
    }

    public static Specification<Equipamento> filtrar(FiltroEquipamentos f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.numeroSerie() != null && !f.numeroSerie().isBlank()) p.add(cb.like(root.get("numeroSerie"),
                    "%" + f.numeroSerie().strip().toUpperCase() + "%"));
            if (f.tipoItemId() != null) p.add(cb.equal(root.get("tipoItem").get("id"), f.tipoItemId()));
            if (f.local() != null) p.add(cb.equal(root.get("local"), f.local()));
            if (f.estado() != null) p.add(cb.equal(root.get("estado"), f.estado()));
            if (f.tecnicoId() != null) p.add(cb.equal(root.get("tecnico").get("id"), f.tecnicoId()));
            if (f.clienteId() != null) p.add(cb.equal(root.get("cliente").get("id"), f.clienteId()));
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
