package br.com.jnet.sgt.checklist.dto;

import br.com.jnet.sgt.checklist.dominio.ModeloChecklist;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;

import java.time.Instant;
import java.util.List;

public record ModeloChecklistResponse(TipoOrdem tipoOrdem, boolean exigeMedicoes, List<Item> itens, Instant atualizadoEm) {

    public record Item(Long id, String descricao, boolean obrigatorio) {
    }

    public static ModeloChecklistResponse de(ModeloChecklist m) {
        return new ModeloChecklistResponse(m.getTipoOrdem(), m.isExigeMedicoes(),
                m.getItens().stream().map(i -> new Item(i.getId(), i.getDescricao(), i.isObrigatorio())).toList(),
                m.getAtualizadoEm());
    }
}
