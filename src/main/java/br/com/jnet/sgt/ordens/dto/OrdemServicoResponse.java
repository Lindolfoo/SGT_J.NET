package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.*;

import java.time.Instant;
import java.time.LocalDate;

public record OrdemServicoResponse(
        Long id,
        TipoOrdem tipo,
        StatusOrdem status,
        String descricao,
        Long clienteId,
        String clienteNome,
        String clienteEndereco,
        String clienteTelefone,
        Long tecnicoId,
        String tecnicoNome,
        LocalDate dataAgendada,
        Periodo periodo,
        String motivoCancelamento,
        Long ordemOrigemId,
        Instant criadoEm,
        Instant atualizadoEm) {

    public static OrdemServicoResponse de(OrdemServico o) {
        Cliente c = o.getCliente();
        Tecnico t = o.getTecnico();
        return new OrdemServicoResponse(
                o.getId(), o.getTipo(), o.getStatus(), o.getDescricao(),
                c.getId(), c.getNome(), c.getEndereco(), c.getTelefone(),
                t == null ? null : t.getId(), t == null ? null : t.getNome(),
                o.getDataAgendada(), o.getPeriodo(), o.getMotivoCancelamento(),
                o.getOrdemOrigem() == null ? null : o.getOrdemOrigem().getId(),
                o.getCriadoEm(), o.getAtualizadoEm());
    }
}
