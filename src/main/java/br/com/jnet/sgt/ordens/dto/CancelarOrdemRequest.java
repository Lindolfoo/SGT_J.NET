package br.com.jnet.sgt.ordens.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelarOrdemRequest(@NotBlank(message = "o cancelamento exige um motivo") @Size(max = 500) String motivo) {
}
