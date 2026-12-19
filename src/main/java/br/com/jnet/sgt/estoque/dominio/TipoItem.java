package br.com.jnet.sgt.estoque.dominio;

import br.com.jnet.sgt.comum.RegraNegocioException;
import jakarta.persistence.*;

import java.math.BigDecimal;

@Entity
@Table(name = "tipo_item")
public class TipoItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 80)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CategoriaItem categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private Unidade unidade;

    @Column(name = "estoque_minimo", nullable = false, precision = 12, scale = 2)
    private BigDecimal estoqueMinimo;

    @Column(nullable = false)
    private boolean ativo = true;

    protected TipoItem() {
    }

    public TipoItem(String nome, CategoriaItem categoria, Unidade unidade, BigDecimal estoqueMinimo) {
        if (categoria == CategoriaItem.EQUIPAMENTO && unidade != Unidade.UN) {
            throw new RegraNegocioException("Equipamentos com número de série são contados por unidade (UN)");
        }
        this.nome = nome;
        this.categoria = categoria;
        this.unidade = unidade;
        this.estoqueMinimo = estoqueMinimo;
    }

    public void atualizar(String nome, BigDecimal estoqueMinimo, boolean ativo) {
        this.nome = nome;
        this.estoqueMinimo = estoqueMinimo;
        this.ativo = ativo;
    }

    public boolean isEquipamento() {
        return categoria == CategoriaItem.EQUIPAMENTO;
    }

    public void exigirMaterial() {
        if (isEquipamento()) {
            throw new RegraNegocioException(nome + " é controlado por número de série, não por quantidade");
        }
    }

    public void exigirAtivo() {
        if (!ativo) {
            throw new RegraNegocioException("O item " + nome + " está inativo");
        }
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public CategoriaItem getCategoria() { return categoria; }
    public Unidade getUnidade() { return unidade; }
    public BigDecimal getEstoqueMinimo() { return estoqueMinimo; }
    public boolean isAtivo() { return ativo; }
}
