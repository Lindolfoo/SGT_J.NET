package br.com.jnet.sgt.checklist.dto;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.List;

/** Respostas do técnico. {@code itensMarcados} são os ids dos itens do modelo conferidos. */
public record PreencherChecklistRequest(
        List<@NotNull Long> itensMarcados,
        @DecimalMin("-50") @DecimalMax("10") @Digits(integer = 3, fraction = 2) BigDecimal sinalOpticoDbm,
        @PositiveOrZero @Digits(integer = 6, fraction = 1) BigDecimal velocidadeMbps,
        @Size(max = 120) String nomeCliente) {

    public PreencherChecklistRequest {
        itensMarcados = itensMarcados == null ? List.of() : List.copyOf(itensMarcados);
    }
}
