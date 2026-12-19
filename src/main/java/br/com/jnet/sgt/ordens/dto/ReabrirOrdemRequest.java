package br.com.jnet.sgt.ordens.dto;

import jakarta.validation.constraints.Size;

public record ReabrirOrdemRequest(@Size(max = 1000) String descricao) {
}
