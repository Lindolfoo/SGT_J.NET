package br.com.jnet.sgt.ordens.dominio;

import br.com.jnet.sgt.comum.RegraNegocioException;
import jakarta.persistence.*;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Ordem de serviço. As transições de status passam por aqui, para que as regras
 * valham em qualquer caminho (API, telas, testes).
 */
@Entity
@Table(name = "ordem_servico")
public class OrdemServico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cliente_id", nullable = false)
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoOrdem tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOrdem status;

    @Column(length = 1000)
    private String descricao;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Tecnico tecnico;

    @Column(name = "data_agendada")
    private LocalDate dataAgendada;

    @Enumerated(EnumType.STRING)
    @Column(length = 10)
    private Periodo periodo;

    @Column(name = "motivo_cancelamento", length = 500)
    private String motivoCancelamento;

    /** Preenchido quando esta ordem é a reabertura de uma ordem concluída. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ordem_origem_id")
    private OrdemServico ordemOrigem;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    private Long versao;

    protected OrdemServico() {
    }

    private OrdemServico(Cliente cliente, TipoOrdem tipo, String descricao, OrdemServico ordemOrigem) {
        this.cliente = Objects.requireNonNull(cliente);
        this.tipo = Objects.requireNonNull(tipo);
        this.descricao = descricao;
        this.ordemOrigem = ordemOrigem;
        this.status = StatusOrdem.ABERTA;
        this.criadoEm = Instant.now();
        this.atualizadoEm = criadoEm;
    }

    public static OrdemServico abrir(Cliente cliente, TipoOrdem tipo, String descricao) {
        return new OrdemServico(cliente, tipo, descricao, null);
    }

    /** Uma ordem concluída não volta a Aberta: a reabertura é uma nova ordem ligada a esta. */
    public OrdemServico reabrir(String descricao) {
        if (status != StatusOrdem.CONCLUIDA) {
            throw new RegraNegocioException("Só é possível reabrir uma ordem concluída (status atual: " + status + ")");
        }
        String texto = (descricao == null || descricao.isBlank()) ? "Reabertura da OS #" + id : descricao;
        return new OrdemServico(cliente, tipo, texto, this);
    }

    /** Atribui (ou reagenda) a ordem para um técnico, data e período. */
    public void agendar(Tecnico tecnico, LocalDate data, Periodo periodo) {
        exigirTransicao(StatusOrdem.AGENDADA);
        if (!tecnico.isAtivo()) {
            throw new RegraNegocioException("O técnico " + tecnico.getNome() + " está inativo");
        }
        this.tecnico = tecnico;
        this.dataAgendada = Objects.requireNonNull(data);
        this.periodo = Objects.requireNonNull(periodo);
        mudarPara(StatusOrdem.AGENDADA);
    }

    /** Execução em campo: Agendada → Em andamento → Concluída. */
    public void avancarExecucao(StatusOrdem novo) {
        if (novo != StatusOrdem.EM_ANDAMENTO && novo != StatusOrdem.CONCLUIDA) {
            throw new RegraNegocioException(
                    "Use a atribuição para agendar e o cancelamento para cancelar; aqui só Em andamento ou Concluída");
        }
        exigirTransicao(novo);
        mudarPara(novo);
    }

    public void cancelar(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            throw new RegraNegocioException("O cancelamento exige um motivo");
        }
        exigirTransicao(StatusOrdem.CANCELADA);
        this.motivoCancelamento = motivo.strip();
        mudarPara(StatusOrdem.CANCELADA);
    }

    public boolean isDoTecnicoDoUsuario(Long usuarioId) {
        return tecnico != null && tecnico.pertenceAoUsuario(usuarioId);
    }

    private void exigirTransicao(StatusOrdem novo) {
        if (!status.podeIrPara(novo)) {
            throw new RegraNegocioException("Não é possível passar a ordem de " + status + " para " + novo);
        }
    }

    private void mudarPara(StatusOrdem novo) {
        this.status = novo;
        this.atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public Cliente getCliente() { return cliente; }
    public TipoOrdem getTipo() { return tipo; }
    public StatusOrdem getStatus() { return status; }
    public String getDescricao() { return descricao; }
    public Tecnico getTecnico() { return tecnico; }
    public LocalDate getDataAgendada() { return dataAgendada; }
    public Periodo getPeriodo() { return periodo; }
    public String getMotivoCancelamento() { return motivoCancelamento; }
    public OrdemServico getOrdemOrigem() { return ordemOrigem; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
