package br.com.jnet.sgt.estoque.dto;

import java.util.List;

public record EstoqueTecnicoResponse(
        Long tecnicoId, String tecnicoNome, List<EquipamentoResponse> equipamentos, List<MaterialComTecnico> materiais) {
}
