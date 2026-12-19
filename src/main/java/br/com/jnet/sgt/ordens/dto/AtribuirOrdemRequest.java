package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.Periodo;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record AtribuirOrdemRequest(
        @NotNull Long tecnicoId,
        @NotNull @FutureOrPresent LocalDate data,
        @NotNull Periodo periodo) {
}
