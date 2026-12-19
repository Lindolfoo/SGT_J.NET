package br.com.jnet.sgt.checklist.servico;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.checklist.dominio.AlertaSinal;
import br.com.jnet.sgt.checklist.dominio.FaixaSinal;
import br.com.jnet.sgt.checklist.dto.AlertaSinalResponse;
import br.com.jnet.sgt.checklist.dto.FaixaSinalDto;
import br.com.jnet.sgt.checklist.repositorio.AlertaSinalRepository;
import br.com.jnet.sgt.checklist.repositorio.ChecklistPreenchidoRepository;
import br.com.jnet.sgt.checklist.repositorio.FaixaSinalRepository;
import br.com.jnet.sgt.ordens.dominio.OrdemConcluidaEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AlertaSinalService {

    private final AlertaSinalRepository alertas;
    private final FaixaSinalRepository faixas;
    private final ChecklistPreenchidoRepository checklists;
    private final UsuarioRepository usuarios;

    public AlertaSinalService(AlertaSinalRepository alertas, FaixaSinalRepository faixas,
                              ChecklistPreenchidoRepository checklists, UsuarioRepository usuarios) {
        this.alertas = alertas;
        this.faixas = faixas;
        this.checklists = checklists;
        this.usuarios = usuarios;
    }

    /** Ao concluir a ordem, sinal fora da faixa gera alerta para o escritório. */
    @EventListener
    void aoConcluir(OrdemConcluidaEvent e) {
        FaixaSinal faixa = faixas.atual();
        checklists.findByOrdemId(e.ordem().getId())
                .map(c -> c.getSinalOpticoDbm())
                .filter(sinal -> !faixa.aceita(sinal))
                .ifPresent(sinal -> alertas.save(new AlertaSinal(e.ordem(), sinal, faixa)));
    }

    @Transactional(readOnly = true)
    public List<AlertaSinalResponse> listar(boolean apenasPendentes) {
        return (apenasPendentes ? alertas.findByLidoEmIsNullOrderByCriadoEmDesc() : alertas.findAllByOrderByCriadoEmDesc())
                .stream().map(AlertaSinalResponse::de).toList();
    }

    public AlertaSinalResponse marcarComoLido(Long id, UsuarioAutenticado quem) {
        AlertaSinal alerta = alertas.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Alerta", id));
        alerta.marcarComoLido(usuarios.getReferenceById(quem.id()));
        return AlertaSinalResponse.de(alerta);
    }

    @Transactional(readOnly = true)
    public FaixaSinalDto faixa() {
        FaixaSinal f = faixas.atual();
        return new FaixaSinalDto(f.getMinimoDbm(), f.getMaximoDbm());
    }

    public FaixaSinalDto alterarFaixa(FaixaSinalDto r) {
        FaixaSinal f = faixas.atual();
        f.alterar(r.minimoDbm(), r.maximoDbm());
        return new FaixaSinalDto(f.getMinimoDbm(), f.getMaximoDbm());
    }
}
