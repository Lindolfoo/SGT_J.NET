package br.com.jnet.sgt.ordens.dto;

import br.com.jnet.sgt.ordens.dominio.Periodo;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;

public record AtribuirOrdemRequest(
        @NotNull Long tecnicoId,
        @NotNull @FutureOrPresent @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
        @NotNull Periodo periodo) {
}
