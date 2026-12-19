package br.com.jnet.sgt.ordens.dominio;

import br.com.jnet.sgt.auth.Usuario;
import jakarta.persistence.*;

import java.time.Instant;

/** Registro de cada mudança de status: quem mudou, quando, de qual para qual. */
@Entity
@Table(name = "historico_status")
public class HistoricoStatus {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false, updatable = false)
    private OrdemServico ordemServico;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_anterior", length = 20, updatable = false)
    private StatusOrdem statusAnterior;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_novo", nullable = false, length = 20, updatable = false)
    private StatusOrdem statusNovo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alterado_por_id", nullable = false, updatable = false)
    private Usuario alteradoPor;

    @Column(name = "alterado_em", nullable = false, updatable = false)
    private Instant alteradoEm;

    @Column(length = 500, updatable = false)
    private String observacao;

    protected HistoricoStatus() {
    }

    public HistoricoStatus(OrdemServico ordem, StatusOrdem anterior, Usuario alteradoPor, String observacao) {
        this.ordemServico = ordem;
        this.statusAnterior = anterior;
        this.statusNovo = ordem.getStatus();
        this.alteradoPor = alteradoPor;
        this.alteradoEm = Instant.now();
        this.observacao = observacao;
    }

    public Long getId() { return id; }
    public OrdemServico getOrdemServico() { return ordemServico; }
    public StatusOrdem getStatusAnterior() { return statusAnterior; }
    public StatusOrdem getStatusNovo() { return statusNovo; }
    public Usuario getAlteradoPor() { return alteradoPor; }
    public Instant getAlteradoEm() { return alteradoEm; }
    public String getObservacao() { return observacao; }
}
