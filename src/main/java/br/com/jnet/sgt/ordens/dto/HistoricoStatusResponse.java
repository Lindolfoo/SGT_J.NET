package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.HistoricoStatus;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;

import java.time.Instant;

public record HistoricoStatusResponse(
        StatusOrdem statusAnterior, StatusOrdem statusNovo, String alteradoPor, Instant alteradoEm, String observacao) {

    public static HistoricoStatusResponse de(HistoricoStatus h) {
        return new HistoricoStatusResponse(
                h.getStatusAnterior(), h.getStatusNovo(), h.getAlteradoPor().getNome(), h.getAlteradoEm(), h.getObservacao());
    }
}
