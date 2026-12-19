package br.com.jnet.sgt.ordens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Equipamento recolhido do cliente; {@code funcionando = false} marca como defeituoso. */
public record EquipamentoRetirado(@NotBlank @Size(max = 60) String numeroSerie, @NotNull Boolean funcionando) {
}
