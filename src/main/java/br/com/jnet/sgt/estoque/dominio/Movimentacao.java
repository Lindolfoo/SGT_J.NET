package br.com.jnet.sgt.estoque.dominio;

import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.ordens.dominio.Cliente;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import jakarta.persistence.*;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;
import java.time.Instant;

/**
 * Registro imutável de uma movimentação: o quê, quanto, de onde, para onde, quem e quando.
 * O banco também recusa UPDATE e DELETE (trigger na migração V3).
 */
@Entity
@Immutable
@Table(name = "movimentacao")
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoMovimentacao tipo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_item_id", nullable = false)
    private TipoItem tipoItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "equipamento_id")
    private Equipamento equipamento;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "origem_local", nullable = false, length = 20)
    private Local origemLocal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origem_tecnico_id")
    private Tecnico origemTecnico;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "origem_cliente_id")
    private Cliente origemCliente;

    @Enumerated(EnumType.STRING)
    @Column(name = "destino_local", nullable = false, length = 20)
    private Local destinoLocal;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destino_tecnico_id")
    private Tecnico destinoTecnico;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "destino_cliente_id")
    private Cliente destinoCliente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ordem_servico_id")
    private OrdemServico ordemServico;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Column(length = 500)
    private String observacao;

    protected Movimentacao() {
    }

    private Movimentacao(TipoMovimentacao tipo, TipoItem tipoItem, Equipamento equipamento, BigDecimal quantidade,
                         Ponto origem, Ponto destino, OrdemServico ordem, Usuario usuario, String observacao) {
        this.tipo = tipo;
        this.tipoItem = tipoItem;
        this.equipamento = equipamento;
        this.quantidade = quantidade;
        this.origemLocal = origem.local();
        this.origemTecnico = origem.tecnico();
        this.origemCliente = origem.cliente();
        this.destinoLocal = destino.local();
        this.destinoTecnico = destino.tecnico();
        this.destinoCliente = destino.cliente();
        this.ordemServico = ordem;
        this.usuario = usuario;
        this.criadoEm = Instant.now();
        this.observacao = observacao;
    }

    public static Movimentacao deEquipamento(TipoMovimentacao tipo, Equipamento e, Ponto origem, Ponto destino,
                                             OrdemServico ordem, Usuario usuario, String observacao) {
        return new Movimentacao(tipo, e.getTipoItem(), e, BigDecimal.ONE, origem, destino, ordem, usuario, observacao);
    }

    public static Movimentacao deMaterial(TipoMovimentacao tipo, TipoItem item, BigDecimal quantidade, Ponto origem,
                                          Ponto destino, OrdemServico ordem, Usuario usuario, String observacao) {
        return new Movimentacao(tipo, item, null, quantidade, origem, destino, ordem, usuario, observacao);
    }

    public Ponto origem() {
        return new Ponto(origemLocal, origemTecnico, origemCliente);
    }

    public Ponto destino() {
        return new Ponto(destinoLocal, destinoTecnico, destinoCliente);
    }

    public Long getId() { return id; }
    public TipoMovimentacao getTipo() { return tipo; }
    public TipoItem getTipoItem() { return tipoItem; }
    public Equipamento getEquipamento() { return equipamento; }
    public BigDecimal getQuantidade() { return quantidade; }
    public OrdemServico getOrdemServico() { return ordemServico; }
    public Usuario getUsuario() { return usuario; }
    public Instant getCriadoEm() { return criadoEm; }
    public String getObservacao() { return observacao; }
}
