package br.com.jnet.sgt.checklist.dominio;

import jakarta.persistence.*;

@Entity
@Table(name = "item_checklist")
public class ItemChecklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "modelo_id", nullable = false)
    private ModeloChecklist modelo;

    @Column(nullable = false, length = 120)
    private String descricao;

    @Column(nullable = false)
    private boolean obrigatorio;

    @Column(nullable = false)
    private int posicao;

    protected ItemChecklist() {
    }

    ItemChecklist(ModeloChecklist modelo, String descricao, boolean obrigatorio, int posicao) {
        this.modelo = modelo;
        this.descricao = descricao;
        this.obrigatorio = obrigatorio;
        this.posicao = posicao;
    }

    public Long getId() { return id; }
    public String getDescricao() { return descricao; }
    public boolean isObrigatorio() { return obrigatorio; }
    public int getPosicao() { return posicao; }
}
