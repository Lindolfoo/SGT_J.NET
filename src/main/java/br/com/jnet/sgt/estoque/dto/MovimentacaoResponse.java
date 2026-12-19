package br.com.jnet.sgt.estoque.dto;

import br.com.jnet.sgt.estoque.dominio.Movimentacao;
import br.com.jnet.sgt.estoque.dominio.TipoMovimentacao;

import java.math.BigDecimal;
import java.time.Instant;

public record MovimentacaoResponse(
        Long id, TipoMovimentacao tipo, String item, String numeroSerie, BigDecimal quantidade,
        String origem, String destino, Long ordemServicoId, String usuario, Instant criadoEm, String observacao) {

    public static MovimentacaoResponse de(Movimentacao m) {
        return new MovimentacaoResponse(m.getId(), m.getTipo(), m.getTipoItem().getNome(),
                m.getEquipamento() == null ? null : m.getEquipamento().getNumeroSerie(),
                m.getQuantidade(), m.origem().descricao(), m.destino().descricao(),
                m.getOrdemServico() == null ? null : m.getOrdemServico().getId(),
                m.getUsuario().getNome(), m.getCriadoEm(), m.getObservacao());
    }
}
