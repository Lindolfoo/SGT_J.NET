package br.com.jnet.sgt.checklist.dominio;

import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** Checklist respondido pelo técnico em campo; um por ordem de serviço. */
@Entity
@Table(name = "checklist_preenchido")
public class ChecklistPreenchido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false, unique = true)
    private OrdemServico ordem;

    @Column(name = "exige_medicoes", nullable = false)
    private boolean exigeMedicoes;

    @OneToMany(mappedBy = "checklist", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("posicao")
    private List<RespostaItem> respostas = new ArrayList<>();

    @Column(name = "sinal_optico_dbm", precision = 5, scale = 2)
    private BigDecimal sinalOpticoDbm;

    @Column(name = "velocidade_mbps", precision = 7, scale = 1)
    private BigDecimal velocidadeMbps;

    @Column(name = "nome_cliente", length = 120)
    private String nomeCliente;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "preenchido_por_id", nullable = false)
    private Usuario preenchidoPor;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    private Long versao;

    protected ChecklistPreenchido() {
    }

    public ChecklistPreenchido(OrdemServico ordem) {
        this.ordem = ordem;
    }

    /** Regrava as respostas a partir do modelo atual e dos itens marcados. */
    public void preencher(ModeloChecklist modelo, Set<Long> itensMarcados, BigDecimal sinalOpticoDbm,
                          BigDecimal velocidadeMbps, String nomeCliente, Usuario quem) {
        this.exigeMedicoes = modelo.isExigeMedicoes();
        respostas.clear();
        for (ItemChecklist item : modelo.getItens()) {
            respostas.add(new RespostaItem(this, item, itensMarcados.contains(item.getId())));
        }
        this.sinalOpticoDbm = sinalOpticoDbm;
        this.velocidadeMbps = velocidadeMbps;
        this.nomeCliente = nomeCliente == null || nomeCliente.isBlank() ? null : nomeCliente.strip();
        this.preenchidoPor = quem;
        this.atualizadoEm = Instant.now();
    }

    /** O que ainda falta para o checklist estar completo; vazio quando está. */
    public List<String> pendencias() {
        List<String> faltando = new ArrayList<>();
        respostas.stream()
                .filter(r -> r.isObrigatorio() && !r.isMarcado())
                .forEach(r -> faltando.add("Item não conferido: " + r.getDescricao()));
        if (exigeMedicoes && sinalOpticoDbm == null) faltando.add("Informe o sinal óptico medido (dBm)");
        if (exigeMedicoes && velocidadeMbps == null) faltando.add("Informe a velocidade testada (Mbps)");
        if (nomeCliente == null) faltando.add("Informe o nome do cliente que confirmou o atendimento");
        return faltando;
    }

    public Long getId() { return id; }
    public OrdemServico getOrdem() { return ordem; }
    public boolean isExigeMedicoes() { return exigeMedicoes; }
    public List<RespostaItem> getRespostas() { return List.copyOf(respostas); }
    public BigDecimal getSinalOpticoDbm() { return sinalOpticoDbm; }
    public BigDecimal getVelocidadeMbps() { return velocidadeMbps; }
    public String getNomeCliente() { return nomeCliente; }
    public Usuario getPreenchidoPor() { return preenchidoPor; }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
