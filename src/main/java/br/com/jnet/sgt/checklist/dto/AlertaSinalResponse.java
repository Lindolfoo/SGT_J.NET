package br.com.jnet.sgt.checklist.dto;

import br.com.jnet.sgt.checklist.dominio.AlertaSinal;

import java.math.BigDecimal;
import java.time.Instant;

public record AlertaSinalResponse(
        Long id, Long ordemId, String clienteNome, String clienteEndereco, String tecnicoNome,
        BigDecimal sinalMedidoDbm, BigDecimal minimoDbm, BigDecimal maximoDbm,
        Instant criadoEm, Instant lidoEm, String lidoPor) {

    public static AlertaSinalResponse de(AlertaSinal a) {
        var o = a.getOrdem();
        return new AlertaSinalResponse(a.getId(), o.getId(), o.getCliente().getNome(), o.getCliente().getEndereco(),
                o.getTecnico() == null ? null : o.getTecnico().getNome(),
                a.getSinalMedidoDbm(), a.getMinimoDbm(), a.getMaximoDbm(), a.getCriadoEm(), a.getLidoEm(),
                a.getLidoPor() == null ? null : a.getLidoPor().getNome());
    }
}
