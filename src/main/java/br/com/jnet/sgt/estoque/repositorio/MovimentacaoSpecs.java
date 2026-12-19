package br.com.jnet.sgt.estoque.repositorio;

import br.com.jnet.sgt.estoque.dominio.Movimentacao;
import br.com.jnet.sgt.estoque.dto.FiltroMovimentacoes;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

public final class MovimentacaoSpecs {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    private MovimentacaoSpecs() {
    }

    public static Specification<Movimentacao> filtrar(FiltroMovimentacoes f) {
        return (root, query, cb) -> {
            List<Predicate> p = new ArrayList<>();
            if (f.tipo() != null) p.add(cb.equal(root.get("tipo"), f.tipo()));
            if (f.tipoItemId() != null) p.add(cb.equal(root.get("tipoItem").get("id"), f.tipoItemId()));
            if (f.ordemServicoId() != null) p.add(cb.equal(root.get("ordemServico").get("id"), f.ordemServicoId()));
            if (f.tecnicoId() != null) p.add(cb.or(
                    cb.equal(root.get("origemTecnico").get("id"), f.tecnicoId()),
                    cb.equal(root.get("destinoTecnico").get("id"), f.tecnicoId())));
            if (f.dataDe() != null) p.add(cb.greaterThanOrEqualTo(root.get("criadoEm"),
                    f.dataDe().atStartOfDay(FUSO).toInstant()));
            if (f.dataAte() != null) p.add(cb.lessThan(root.get("criadoEm"),
                    f.dataAte().plusDays(1).atStartOfDay(FUSO).toInstant()));
            return cb.and(p.toArray(Predicate[]::new));
        };
    }
}
