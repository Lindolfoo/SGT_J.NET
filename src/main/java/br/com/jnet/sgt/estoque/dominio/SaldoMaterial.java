package br.com.jnet.sgt.estoque.dominio;

import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import jakarta.persistence.*;

import java.math.BigDecimal;

/**
 * Saldo de um material em um lugar (almoxarifado quando {@code tecnico} é nulo).
 * Só muda junto com uma {@link Movimentacao}; o lock otimista impede que duas
 * saídas simultâneas usem o mesmo saldo.
 */
@Entity
@Table(name = "saldo_material")
public class SaldoMaterial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_item_id", nullable = false)
    private TipoItem tipoItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Tecnico tecnico;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal quantidade = BigDecimal.ZERO;

    @Version
    private Long versao;

    protected SaldoMaterial() {
    }

    public SaldoMaterial(TipoItem tipoItem, Tecnico tecnico) {
        tipoItem.exigirMaterial();
        this.tipoItem = tipoItem;
        this.tecnico = tecnico;
    }

    public void creditar(BigDecimal q) {
        quantidade = quantidade.add(q);
    }

    public void debitar(BigDecimal q) {
        if (quantidade.compareTo(q) < 0) {
            throw new RegraNegocioException("Saldo insuficiente de " + tipoItem.getNome() + " com "
                    + (tecnico == null ? "o almoxarifado" : "o técnico " + tecnico.getNome())
                    + ": disponível " + quantidade.stripTrailingZeros().toPlainString()
                    + ", solicitado " + q.stripTrailingZeros().toPlainString() + " " + tipoItem.getUnidade());
        }
        quantidade = quantidade.subtract(q);
    }

    public Long getId() { return id; }
    public TipoItem getTipoItem() { return tipoItem; }
    public Tecnico getTecnico() { return tecnico; }
    public BigDecimal getQuantidade() { return quantidade; }
}
