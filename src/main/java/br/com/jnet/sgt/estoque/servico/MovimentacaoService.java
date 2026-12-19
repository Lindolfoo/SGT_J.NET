package br.com.jnet.sgt.estoque.servico;

import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.estoque.dominio.*;
import br.com.jnet.sgt.estoque.dto.*;
import br.com.jnet.sgt.estoque.repositorio.EquipamentoRepository;
import br.com.jnet.sgt.estoque.repositorio.MovimentacaoRepository;
import br.com.jnet.sgt.estoque.repositorio.SaldoMaterialRepository;
import br.com.jnet.sgt.ordens.dominio.Cliente;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import br.com.jnet.sgt.ordens.dto.EquipamentoRetirado;
import br.com.jnet.sgt.ordens.dto.MaterialUsado;
import br.com.jnet.sgt.ordens.repositorio.TecnicoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Todas as mudanças de estoque passam por aqui. Cada operação grava uma
 * {@link Movimentacao} imutável e atualiza o lugar do equipamento ou o saldo do
 * material na mesma transação: ou tudo é gravado, ou nada é.
 */
@Service
@Transactional
public class MovimentacaoService {

    private final EquipamentoRepository equipamentos;
    private final SaldoMaterialRepository saldos;
    private final MovimentacaoRepository movimentacoes;
    private final TecnicoRepository tecnicos;
    private final UsuarioRepository usuarios;
    private final TipoItemService tipoItemService;

    public MovimentacaoService(EquipamentoRepository equipamentos, SaldoMaterialRepository saldos,
                               MovimentacaoRepository movimentacoes, TecnicoRepository tecnicos,
                               UsuarioRepository usuarios, TipoItemService tipoItemService) {
        this.equipamentos = equipamentos;
        this.saldos = saldos;
        this.movimentacoes = movimentacoes;
        this.tecnicos = tecnicos;
        this.usuarios = usuarios;
        this.tipoItemService = tipoItemService;
    }

    /** Compra: fornecedor → almoxarifado. */
    public List<MovimentacaoResponse> entrada(EntradaRequest r, UsuarioAutenticado quem) {
        TipoItem tipo = tipoItemService.obter(r.tipoItemId());
        tipo.exigirAtivo();
        Usuario usuario = usuario(quem);
        List<Movimentacao> feitas = new ArrayList<>();

        if (tipo.isEquipamento()) {
            if (r.numerosSerie().isEmpty() || r.quantidade() != null) {
                throw new RegraNegocioException("Para " + tipo.getNome() + " informe os números de série, e não a quantidade");
            }
            List<String> series = normalizar(r.numerosSerie());
            List<String> jaCadastrados = equipamentos.findByNumeroSerieIn(series).stream()
                    .map(Equipamento::getNumeroSerie).toList();
            if (!jaCadastrados.isEmpty()) {
                throw new RegraNegocioException("Números de série já cadastrados: " + String.join(", ", jaCadastrados));
            }
            for (String serie : series) {
                Equipamento e = equipamentos.save(Equipamento.novo(tipo, serie));
                feitas.add(Movimentacao.deEquipamento(TipoMovimentacao.ENTRADA_COMPRA, e, Ponto.FORNECEDOR,
                        Ponto.ALMOXARIFADO, null, usuario, r.observacao()));
            }
        } else {
            if (r.quantidade() == null || !r.numerosSerie().isEmpty()) {
                throw new RegraNegocioException("Para " + tipo.getNome() + " informe a quantidade, e não números de série");
            }
            feitas.add(moverMaterial(TipoMovimentacao.ENTRADA_COMPRA, tipo, r.quantidade(), Ponto.FORNECEDOR,
                    Ponto.ALMOXARIFADO, null, usuario, r.observacao()));
        }
        return salvar(feitas);
    }

    /** Almoxarifado → técnico: o técnico passa a responder pelos itens. */
    public List<MovimentacaoResponse> saidaParaTecnico(TransferenciaTecnicoRequest r, UsuarioAutenticado quem) {
        Tecnico tecnico = tecnico(r.tecnicoId());
        if (!tecnico.isAtivo()) {
            throw new RegraNegocioException("O técnico " + tecnico.getNome() + " está inativo");
        }
        exigirAlgumItem(r);
        Usuario usuario = usuario(quem);
        List<Movimentacao> feitas = new ArrayList<>();
        for (Equipamento e : buscarEquipamentos(r.numerosSerie())) {
            Ponto origem = e.pontoAtual();
            e.entregarAoTecnico(tecnico);
            feitas.add(Movimentacao.deEquipamento(TipoMovimentacao.SAIDA_TECNICO, e, origem, e.pontoAtual(),
                    null, usuario, r.observacao()));
        }
        for (ItemQuantidade m : r.materiais()) {
            TipoItem tipo = tipoItemService.obter(m.tipoItemId());
            feitas.add(moverMaterial(TipoMovimentacao.SAIDA_TECNICO, tipo, m.quantidade(), Ponto.ALMOXARIFADO,
                    Ponto.tecnico(tecnico), null, usuario, r.observacao()));
        }
        return salvar(feitas);
    }

    /** Técnico → almoxarifado. */
    public List<MovimentacaoResponse> devolucaoDoTecnico(TransferenciaTecnicoRequest r, UsuarioAutenticado quem) {
        Tecnico tecnico = tecnico(r.tecnicoId());
        exigirAlgumItem(r);
        Usuario usuario = usuario(quem);
        List<Movimentacao> feitas = new ArrayList<>();
        for (Equipamento e : buscarEquipamentos(r.numerosSerie())) {
            if (e.getTecnico() == null || !e.getTecnico().getId().equals(tecnico.getId())) {
                throw new RegraNegocioException("O equipamento " + e.getNumeroSerie() + " não está com o técnico "
                        + tecnico.getNome() + " (está com " + e.pontoAtual().descricao() + ")");
            }
            Ponto origem = e.pontoAtual();
            e.devolverAoAlmoxarifado();
            feitas.add(Movimentacao.deEquipamento(TipoMovimentacao.DEVOLUCAO_TECNICO, e, origem, Ponto.ALMOXARIFADO,
                    null, usuario, r.observacao()));
        }
        for (ItemQuantidade m : r.materiais()) {
            TipoItem tipo = tipoItemService.obter(m.tipoItemId());
            feitas.add(moverMaterial(TipoMovimentacao.DEVOLUCAO_TECNICO, tipo, m.quantidade(), Ponto.tecnico(tecnico),
                    Ponto.ALMOXARIFADO, null, usuario, r.observacao()));
        }
        return salvar(feitas);
    }

    /** Cliente → almoxarifado, registrando se o equipamento voltou funcionando ou com defeito. */
    public MovimentacaoResponse retirada(RetiradaRequest r, UsuarioAutenticado quem) {
        Equipamento e = buscarEquipamentos(List.of(r.numeroSerie())).getFirst();
        Ponto origem = e.pontoAtual();
        e.retirarDoCliente(r.estado(), null);
        return salvar(List.of(Movimentacao.deEquipamento(TipoMovimentacao.RETIRADA, e, origem, Ponto.ALMOXARIFADO,
                null, usuario(quem), observacaoRetirada(r.estado(), r.observacao())))).getFirst();
    }

    /**
     * Baixa automática na conclusão da ordem: equipamentos instalados passam do técnico
     * para o cliente, retirados voltam ao almoxarifado e materiais saem do saldo do técnico.
     */
    public void baixarPorConclusao(OrdemServico ordem, Long usuarioId, List<String> instalados,
                                   List<EquipamentoRetirado> retirados, List<MaterialUsado> materiais) {
        Tecnico tecnico = ordem.getTecnico();
        Cliente cliente = ordem.getCliente();
        Usuario usuario = usuarios.getReferenceById(usuarioId);
        List<Movimentacao> feitas = new ArrayList<>();

        normalizar(concatenar(instalados, retirados));
        for (Equipamento e : buscarEquipamentos(instalados)) {
            Ponto origem = e.pontoAtual();
            e.instalarNoCliente(cliente, tecnico);
            feitas.add(Movimentacao.deEquipamento(TipoMovimentacao.INSTALACAO, e, origem, e.pontoAtual(),
                    ordem, usuario, null));
        }
        for (EquipamentoRetirado r : retirados) {
            Equipamento e = buscarEquipamentos(List.of(r.numeroSerie())).getFirst();
            EstadoEquipamento estado = r.funcionando() ? EstadoEquipamento.FUNCIONANDO : EstadoEquipamento.DEFEITO;
            Ponto origem = e.pontoAtual();
            e.retirarDoCliente(estado, cliente);
            feitas.add(Movimentacao.deEquipamento(TipoMovimentacao.RETIRADA, e, origem, Ponto.ALMOXARIFADO,
                    ordem, usuario, observacaoRetirada(estado, null)));
        }
        for (MaterialUsado m : materiais) {
            TipoItem tipo = tipoItemService.obter(m.tipoItemId());
            feitas.add(moverMaterial(TipoMovimentacao.CONSUMO, tipo, m.quantidade(), Ponto.tecnico(tecnico),
                    Ponto.cliente(cliente), ordem, usuario, null));
        }
        movimentacoes.saveAll(feitas);
    }

    /** Debita a origem e credita o destino (quando são lugares com saldo) e cria o registro. */
    private Movimentacao moverMaterial(TipoMovimentacao tipoMov, TipoItem tipo, BigDecimal quantidade, Ponto origem,
                                       Ponto destino, OrdemServico ordem, Usuario usuario, String observacao) {
        tipo.exigirMaterial();
        if (temSaldo(origem)) {
            saldoEm(tipo, origem).debitar(quantidade);
        }
        if (temSaldo(destino)) {
            tipo.exigirAtivo();
            saldoEm(tipo, destino).creditar(quantidade);
        }
        return Movimentacao.deMaterial(tipoMov, tipo, quantidade, origem, destino, ordem, usuario, observacao);
    }

    private static boolean temSaldo(Ponto p) {
        return p.local() == Local.ALMOXARIFADO || p.local() == Local.TECNICO;
    }

    private SaldoMaterial saldoEm(TipoItem tipo, Ponto p) {
        Tecnico tecnico = p.tecnico();
        return (tecnico == null
                ? saldos.findByTipoItemIdAndTecnicoIsNull(tipo.getId())
                : saldos.findByTipoItemIdAndTecnicoId(tipo.getId(), tecnico.getId()))
                .orElseGet(() -> saldos.save(new SaldoMaterial(tipo, tecnico)));
    }

    private List<Equipamento> buscarEquipamentos(List<String> numerosSerie) {
        List<String> series = normalizar(numerosSerie);
        if (series.isEmpty()) {
            return List.of();
        }
        List<Equipamento> encontrados = equipamentos.findByNumeroSerieIn(series);
        if (encontrados.size() != series.size()) {
            Set<String> achados = new HashSet<>();
            encontrados.forEach(e -> achados.add(e.getNumeroSerie()));
            List<String> faltando = series.stream().filter(s -> !achados.contains(s)).toList();
            throw new RecursoNaoEncontradoException("Equipamento com número de série", String.join(", ", faltando));
        }
        return encontrados;
    }

    private static List<String> normalizar(List<String> numerosSerie) {
        List<String> series = numerosSerie.stream().map(s -> s.strip().toUpperCase()).toList();
        Set<String> vistos = new HashSet<>();
        for (String s : series) {
            if (!vistos.add(s)) {
                throw new RegraNegocioException("O número de série " + s + " aparece mais de uma vez");
            }
        }
        return series;
    }

    private static List<String> concatenar(List<String> instalados, List<EquipamentoRetirado> retirados) {
        List<String> todos = new ArrayList<>(instalados);
        retirados.forEach(r -> todos.add(r.numeroSerie()));
        return todos;
    }

    private static void exigirAlgumItem(TransferenciaTecnicoRequest r) {
        if (r.numerosSerie().isEmpty() && r.materiais().isEmpty()) {
            throw new RegraNegocioException("Informe ao menos um equipamento ou material");
        }
    }

    private static String observacaoRetirada(EstadoEquipamento estado, String observacao) {
        String base = estado == EstadoEquipamento.DEFEITO ? "Retirado com defeito" : "Retirado funcionando";
        return observacao == null || observacao.isBlank() ? base : base + ". " + observacao;
    }

    private List<MovimentacaoResponse> salvar(List<Movimentacao> feitas) {
        return movimentacoes.saveAll(feitas).stream().map(MovimentacaoResponse::de).toList();
    }

    private Tecnico tecnico(Long id) {
        return tecnicos.findById(id).orElseThrow(() -> new RecursoNaoEncontradoException("Técnico", id));
    }

    private Usuario usuario(UsuarioAutenticado quem) {
        return usuarios.getReferenceById(quem.id());
    }
}
