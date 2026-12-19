package br.com.jnet.sgt.checklist.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record ModeloChecklistRequest(
        boolean exigeMedicoes,
        @NotEmpty @Size(max = 30) List<@Valid @NotNull Item> itens) {

    public record Item(@NotBlank @Size(max = 120) String descricao, boolean obrigatorio) {
    }
}
