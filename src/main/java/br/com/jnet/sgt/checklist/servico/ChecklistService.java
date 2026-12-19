package br.com.jnet.sgt.checklist.servico;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.checklist.dominio.*;
import br.com.jnet.sgt.checklist.dto.ChecklistResponse;
import br.com.jnet.sgt.checklist.dto.PreencherChecklistRequest;
import br.com.jnet.sgt.checklist.repositorio.ChecklistPreenchidoRepository;
import br.com.jnet.sgt.checklist.repositorio.FaixaSinalRepository;
import br.com.jnet.sgt.checklist.repositorio.FotoRepository;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.dominio.StatusOrdem;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@Transactional
public class ChecklistService {

    private final ChecklistPreenchidoRepository checklists;
    private final FotoRepository fotos;
    private final FaixaSinalRepository faixas;
    private final UsuarioRepository usuarios;
    private final ModeloChecklistService modelos;
    private final AcessoOrdem acesso;

    public ChecklistService(ChecklistPreenchidoRepository checklists, FotoRepository fotos, FaixaSinalRepository faixas,
                            UsuarioRepository usuarios, ModeloChecklistService modelos, AcessoOrdem acesso) {
        this.checklists = checklists;
        this.fotos = fotos;
        this.faixas = faixas;
        this.usuarios = usuarios;
        this.modelos = modelos;
        this.acesso = acesso;
    }

    @Transactional(readOnly = true)
    public ChecklistResponse visualizar(Long ordemId, UsuarioAutenticado quem) {
        return montar(acesso.carregar(ordemId, quem));
    }

    public ChecklistResponse preencher(Long ordemId, PreencherChecklistRequest r, UsuarioAutenticado quem) {
        OrdemServico ordem = acesso.carregarParaEdicao(ordemId, quem);
        ModeloChecklist modelo = modelos.obter(ordem.getTipo());

        Set<Long> idsDoModelo = modelo.getItens().stream().map(ItemChecklist::getId).collect(Collectors.toSet());
        Set<Long> marcados = new HashSet<>(r.itensMarcados());
        if (!idsDoModelo.containsAll(marcados)) {
            throw new RegraNegocioException("O modelo de checklist mudou. Recarregue a tela e marque os itens de novo.");
        }

        ChecklistPreenchido checklist = checklists.findByOrdemId(ordemId).orElseGet(() -> new ChecklistPreenchido(ordem));
        checklist.preencher(modelo, marcados, r.sinalOpticoDbm(), r.velocidadeMbps(), r.nomeCliente(),
                usuarios.getReferenceById(quem.id()));
        checklists.save(checklist);
        return montar(ordem);
    }

    /** Tudo o que falta para a ordem poder ser concluída. */
    @Transactional(readOnly = true)
    public List<String> pendenciasParaConcluir(OrdemServico ordem) {
        List<String> pendencias = new ArrayList<>(checklists.findByOrdemId(ordem.getId())
                .map(ChecklistPreenchido::pendencias)
                .orElse(List.of("Preencha e salve o checklist")));
        if (fotos.countByOrdemIdAndTipoNot(ordem.getId(), TipoFoto.ASSINATURA) == 0) {
            pendencias.add("Envie pelo menos uma foto do serviço");
        }
        return pendencias;
    }

    private ChecklistResponse montar(OrdemServico ordem) {
        Optional<ChecklistPreenchido> salvo = checklists.findByOrdemId(ordem.getId());
        FaixaSinal faixa = faixas.atual();
        List<ChecklistResponse.Item> itens;
        boolean exigeMedicoes;

        if (ordem.getStatus() == StatusOrdem.EM_ANDAMENTO || salvo.isEmpty()) {
            // Em edição: itens do modelo atual, com as marcações já salvas
            ModeloChecklist modelo = modelos.obter(ordem.getTipo());
            Set<Long> marcados = salvo.map(c -> c.getRespostas().stream()
                    .filter(RespostaItem::isMarcado).map(RespostaItem::getItemChecklistId)
                    .filter(Objects::nonNull).collect(Collectors.toSet())).orElse(Set.of());
            itens = modelo.getItens().stream()
                    .map(i -> new ChecklistResponse.Item(i.getId(), i.getDescricao(), i.isObrigatorio(), marcados.contains(i.getId())))
                    .toList();
            exigeMedicoes = modelo.isExigeMedicoes();
        } else {
            // Encerrada: exatamente o que foi respondido
            itens = salvo.get().getRespostas().stream()
                    .map(r -> new ChecklistResponse.Item(r.getItemChecklistId(), r.getDescricao(), r.isObrigatorio(), r.isMarcado()))
                    .toList();
            exigeMedicoes = salvo.get().isExigeMedicoes();
        }

        var sinal = salvo.map(ChecklistPreenchido::getSinalOpticoDbm).orElse(null);
        List<String> pendencias = pendenciasParaConcluir(ordem);
        return new ChecklistResponse(
                ordem.getId(), ordem.getTipo(), ordem.getStatus(), salvo.isPresent(), itens, exigeMedicoes,
                sinal, salvo.map(ChecklistPreenchido::getVelocidadeMbps).orElse(null),
                faixa.getMinimoDbm(), faixa.getMaximoDbm(), sinal == null ? null : !faixa.aceita(sinal),
                salvo.map(ChecklistPreenchido::getNomeCliente).orElse(null),
                fotos.countByOrdemIdAndTipoNot(ordem.getId(), TipoFoto.ASSINATURA),
                pendencias, pendencias.isEmpty(),
                salvo.map(c -> c.getPreenchidoPor().getNome()).orElse(null),
                salvo.map(ChecklistPreenchido::getAtualizadoEm).orElse(null));
    }
}
