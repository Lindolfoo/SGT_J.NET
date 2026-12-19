package br.com.jnet.sgt.checklist.servico;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import br.com.jnet.sgt.ordens.repositorio.OrdemServicoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Carrega a ordem aplicando a regra: admin vê todas, técnico só as próprias. */
@Component
class AcessoOrdem {

    private final OrdemServicoRepository ordens;

    AcessoOrdem(OrdemServicoRepository ordens) {
        this.ordens = ordens;
    }

    OrdemServico carregar(Long ordemId, UsuarioAutenticado quem) {
        OrdemServico ordem = ordens.findById(ordemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Ordem de serviço", ordemId));
        if (!quem.isAdmin() && !ordem.isDoTecnicoDoUsuario(quem.id())) {
            throw new AccessDeniedException("Esta ordem não está atribuída a você");
        }
        return ordem;
    }

    /** Checklist e fotos só mudam enquanto o serviço está em andamento. */
    OrdemServico carregarParaEdicao(Long ordemId, UsuarioAutenticado quem) {
        OrdemServico ordem = carregar(ordemId, quem);
        if (ordem.getStatus() != StatusOrdem.EM_ANDAMENTO) {
            throw new RegraNegocioException("O checklist e as fotos só podem ser alterados com a ordem em andamento"
                    + " (status atual: " + ordem.getStatus() + ")");
        }
        return ordem;
    }
}
