package br.com.jnet.sgt.estoque.servico;

import br.com.jnet.sgt.ordens.dominio.OrdemConcluidaEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Ouve a conclusão de ordens (Módulo 1) e dá baixa no estoque. É síncrono e roda
 * na mesma transação: se faltar saldo ou o equipamento não estiver com o técnico,
 * a ordem não é concluída.
 */
@Component
class BaixaNaConclusaoDaOrdem {

    private final MovimentacaoService movimentacoes;

    BaixaNaConclusaoDaOrdem(MovimentacaoService movimentacoes) {
        this.movimentacoes = movimentacoes;
    }

    @EventListener
    void aoConcluir(OrdemConcluidaEvent e) {
        movimentacoes.baixarPorConclusao(e.ordem(), e.usuarioId(),
                e.equipamentosInstalados(), e.equipamentosRetirados(), e.materiaisUsados());
    }
}
