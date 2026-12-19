package br.com.jnet.sgt.checklist.dominio;

import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

/** Avisa o escritório de que uma ordem foi concluída com sinal óptico fora da faixa. */
@Entity
@Table(name = "alerta_sinal")
public class AlertaSinal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false, unique = true)
    private OrdemServico ordem;

    @Column(name = "sinal_medido_dbm", nullable = false, precision = 5, scale = 2)
    private BigDecimal sinalMedidoDbm;

    @Column(name = "minimo_dbm", nullable = false, precision = 5, scale = 2)
    private BigDecimal minimoDbm;

    @Column(name = "maximo_dbm", nullable = false, precision = 5, scale = 2)
    private BigDecimal maximoDbm;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(name = "lido_em")
    private Instant lidoEm;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lido_por_id")
    private Usuario lidoPor;

    protected AlertaSinal() {
    }

    public AlertaSinal(OrdemServico ordem, BigDecimal sinalMedido, FaixaSinal faixa) {
        this.ordem = ordem;
        this.sinalMedidoDbm = sinalMedido;
        this.minimoDbm = faixa.getMinimoDbm();
        this.maximoDbm = faixa.getMaximoDbm();
        this.criadoEm = Instant.now();
    }

    public void marcarComoLido(Usuario quem) {
        if (lidoEm == null) {
            this.lidoEm = Instant.now();
            this.lidoPor = quem;
        }
    }

    public Long getId() { return id; }
    public OrdemServico getOrdem() { return ordem; }
    public BigDecimal getSinalMedidoDbm() { return sinalMedidoDbm; }
    public BigDecimal getMinimoDbm() { return minimoDbm; }
    public BigDecimal getMaximoDbm() { return maximoDbm; }
    public Instant getCriadoEm() { return criadoEm; }
    public Instant getLidoEm() { return lidoEm; }
    public Usuario getLidoPor() { return lidoPor; }
}
