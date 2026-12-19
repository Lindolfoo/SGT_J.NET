package br.com.jnet.sgt.ordens.repositorio;

import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.dto.FiltroOrdens;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class OrdemServicoSpecs {

    private OrdemServicoSpecs() {
    }

    public static Specification<OrdemServico> filtrar(FiltroOrdens f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.status() != null) p.add(cb.equal(root.get("status"), f.status()));
            if (f.tipo() != null) p.add(cb.equal(root.get("tipo"), f.tipo()));
            if (f.tecnicoId() != null) p.add(cb.equal(root.get("tecnico").get("id"), f.tecnicoId()));
            if (f.clienteId() != null) p.add(cb.equal(root.get("cliente").get("id"), f.clienteId()));
            if (f.dataDe() != null) p.add(cb.greaterThanOrEqualTo(root.get("dataAgendada"), f.dataDe()));
            if (f.dataAte() != null) p.add(cb.lessThanOrEqualTo(root.get("dataAgendada"), f.dataAte()));
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
