package br.com.jnet.sgt.checklist.dto;

import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/**
 * Checklist de uma ordem como o técnico e o escritório veem. {@code pendencias} lista
 * o que falta para concluir; {@code podeConcluir} é verdadeiro quando não falta nada.
 */
public record ChecklistResponse(
        Long ordemId,
        TipoOrdem tipoOrdem,
        StatusOrdem statusOrdem,
        boolean preenchido,
        List<Item> itens,
        boolean exigeMedicoes,
        BigDecimal sinalOpticoDbm,
        BigDecimal velocidadeMbps,
        BigDecimal faixaMinimaDbm,
        BigDecimal faixaMaximaDbm,
        Boolean sinalForaDaFaixa,
        String nomeCliente,
        long totalFotos,
        List<String> pendencias,
        boolean podeConcluir,
        String preenchidoPor,
        Instant atualizadoEm) {

    public record Item(Long itemId, String descricao, boolean obrigatorio, boolean marcado) {
    }
}
