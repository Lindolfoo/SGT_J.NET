package br.com.jnet.sgt.checklist.servico;

import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.servico.RequisitoConclusao;
import org.springframework.stereotype.Component;

import java.util.List;

/** A ordem só pode ser concluída com o checklist completo e pelo menos uma foto. */
@Component
class ChecklistCompletoNaConclusao implements RequisitoConclusao {

    private final ChecklistService checklists;

    ChecklistCompletoNaConclusao(ChecklistService checklists) {
        this.checklists = checklists;
    }

    @Override
    public void verificar(OrdemServico ordem) {
        List<String> pendencias = checklists.pendenciasParaConcluir(ordem);
        if (!pendencias.isEmpty()) {
            throw new RegraNegocioException("Não é possível concluir a ordem: " + String.join("; ", pendencias));
        }
    }
}
