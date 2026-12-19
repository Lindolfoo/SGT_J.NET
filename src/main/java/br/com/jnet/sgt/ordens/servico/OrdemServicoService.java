package br.com.jnet.sgt.ordens.servico;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.*;
import br.com.jnet.sgt.ordens.dto.*;
import br.com.jnet.sgt.ordens.repositorio.HistoricoStatusRepository;
import br.com.jnet.sgt.ordens.repositorio.OrdemServicoRepository;
import br.com.jnet.sgt.ordens.repositorio.OrdemServicoSpecs;
import br.com.jnet.sgt.ordens.repositorio.TecnicoRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.EnumSet;
import java.util.List;

/**
 * Casos de uso das ordens de serviço. Quem pode chamar cada operação é controlado
 * no controller (@PreAuthorize); aqui ficam as regras que dependem da ordem em si,
 * como "o técnico só mexe nas próprias ordens".
 */
@Service
@Transactional
public class OrdemServicoService {

    /** A agenda mostra o que falta e o que já foi feito no dia. */
    private static final EnumSet<StatusOrdem> STATUS_DA_AGENDA =
            EnumSet.of(StatusOrdem.AGENDADA, StatusOrdem.EM_ANDAMENTO, StatusOrdem.CONCLUIDA);
    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final OrdemServicoRepository ordens;
    private final HistoricoStatusRepository historicos;
    private final TecnicoRepository tecnicos;
    private final UsuarioRepository usuarios;
    private final ClienteService clienteService;
    private final TecnicoService tecnicoService;
    private final ApplicationEventPublisher eventos;
    private final List<RequisitoConclusao> requisitosConclusao;

    public OrdemServicoService(OrdemServicoRepository ordens, HistoricoStatusRepository historicos,
                               TecnicoRepository tecnicos, UsuarioRepository usuarios,
                               ClienteService clienteService, TecnicoService tecnicoService,
                               ApplicationEventPublisher eventos, List<RequisitoConclusao> requisitosConclusao) {
        this.ordens = ordens;
        this.historicos = historicos;
        this.tecnicos = tecnicos;
        this.usuarios = usuarios;
        this.clienteService = clienteService;
        this.tecnicoService = tecnicoService;
        this.eventos = eventos;
        this.requisitosConclusao = List.copyOf(requisitosConclusao);
    }

    public OrdemServicoResponse abrir(AbrirOrdemRequest r, UsuarioAutenticado quem) {
        Cliente cliente = clienteService.obter(r.clienteId());
        OrdemServico ordem = ordens.save(OrdemServico.abrir(cliente, r.tipo(), r.descricao()));
        registrar(ordem, null, quem, null);
        return OrdemServicoResponse.de(ordem);
    }

    public OrdemServicoResponse atribuir(Long id, AtribuirOrdemRequest r, UsuarioAutenticado quem) {
        OrdemServico ordem = obter(id);
        StatusOrdem anterior = ordem.getStatus();
        Tecnico tecnico = tecnicoService.obter(r.tecnicoId());
        ordem.agendar(tecnico, r.data(), r.periodo());
        String obs = (anterior == StatusOrdem.AGENDADA ? "Reagendada para " : "Agendada para ")
                + tecnico.getNome() + " em " + DATA_BR.format(r.data()) + ", " + r.periodo().getRotulo();
        registrar(ordem, anterior, quem, obs);
        return OrdemServicoResponse.de(ordem);
    }

    public OrdemServicoResponse alterarStatus(Long id, AlterarStatusRequest r, UsuarioAutenticado quem) {
        OrdemServico ordem = obter(id);
        exigirAcesso(ordem, quem);
        StatusOrdem anterior = ordem.getStatus();
        if (r.informouItens() && r.status() != StatusOrdem.CONCLUIDA) {
            throw new RegraNegocioException("Equipamentos e materiais são informados apenas na conclusão da ordem");
        }
        if (r.status() == StatusOrdem.CONCLUIDA && anterior.podeIrPara(StatusOrdem.CONCLUIDA)) {
            requisitosConclusao.forEach(requisito -> requisito.verificar(ordem));
        }
        ordem.avancarExecucao(r.status());
        registrar(ordem, anterior, quem, r.observacao());
        if (ordem.getStatus() == StatusOrdem.CONCLUIDA) {
            eventos.publishEvent(new OrdemConcluidaEvent(ordem, quem.id(),
                    r.equipamentosInstalados(), r.equipamentosRetirados(), r.materiaisUsados()));
        }
        return OrdemServicoResponse.de(ordem);
    }

    public OrdemServicoResponse cancelar(Long id, CancelarOrdemRequest r, UsuarioAutenticado quem) {
        OrdemServico ordem = obter(id);
        StatusOrdem anterior = ordem.getStatus();
        ordem.cancelar(r.motivo());
        registrar(ordem, anterior, quem, ordem.getMotivoCancelamento());
        return OrdemServicoResponse.de(ordem);
    }

    public OrdemServicoResponse reabrir(Long id, ReabrirOrdemRequest r, UsuarioAutenticado quem) {
        OrdemServico original = obter(id);
        OrdemServico nova = ordens.save(original.reabrir(r == null ? null : r.descricao()));
        registrar(nova, null, quem, "Reabertura da OS #" + original.getId());
        return OrdemServicoResponse.de(nova);
    }

    @Transactional(readOnly = true)
    public OrdemServicoResponse buscar(Long id, UsuarioAutenticado quem) {
        OrdemServico ordem = obter(id);
        exigirAcesso(ordem, quem);
        return OrdemServicoResponse.de(ordem);
    }

    @Transactional(readOnly = true)
    public Page<OrdemServicoResponse> listar(FiltroOrdens filtro, Pageable pageable) {
        return ordens.findAll(OrdemServicoSpecs.filtrar(filtro), pageable).map(OrdemServicoResponse::de);
    }

    @Transactional(readOnly = true)
    public List<HistoricoStatusResponse> historico(Long id, UsuarioAutenticado quem) {
        exigirAcesso(obter(id), quem);
        return historicos.findByOrdemServicoIdOrderByAlteradoEmAscIdAsc(id).stream()
                .map(HistoricoStatusResponse::de).toList();
    }

    /** Visão do escritório: agenda do dia de todos os técnicos, ou de um só. */
    @Transactional(readOnly = true)
    public List<OrdemServicoResponse> agenda(LocalDate data, Long tecnicoId) {
        return ordens.agendaDoDia(data, tecnicoId, STATUS_DA_AGENDA).stream().map(OrdemServicoResponse::de).toList();
    }

    /** O que o técnico logado vê no celular. */
    @Transactional(readOnly = true)
    public List<OrdemServicoResponse> minhaAgenda(LocalDate data, UsuarioAutenticado quem) {
        Tecnico tecnico = tecnicos.findByUsuarioId(quem.id())
                .orElseThrow(() -> new RegraNegocioException("O usuário logado não está cadastrado como técnico"));
        return agenda(data, tecnico.getId());
    }

    private void exigirAcesso(OrdemServico ordem, UsuarioAutenticado quem) {
        if (!quem.isAdmin() && !ordem.isDoTecnicoDoUsuario(quem.id())) {
            throw new AccessDeniedException("Esta ordem não está atribuída a você");
        }
    }

    private void registrar(OrdemServico ordem, StatusOrdem anterior, UsuarioAutenticado quem, String observacao) {
        historicos.save(new HistoricoStatus(ordem, anterior, usuarios.getReferenceById(quem.id()), observacao));
    }

    private OrdemServico obter(Long id) {
        return ordens.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Ordem de serviço", id));
    }
}
