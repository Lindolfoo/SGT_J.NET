package br.com.jnet.sgt.checklist.dominio;

import jakarta.persistence.*;

/** Item do checklist como estava no modelo quando foi respondido. */
@Entity
@Table(name = "resposta_item")
public class RespostaItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "checklist_id", nullable = false)
    private ChecklistPreenchido checklist;

    /** Item de origem no modelo; fica nulo se o administrador remover o item depois. */
    @Column(name = "item_checklist_id")
    private Long itemChecklistId;

    @Column(nullable = false, length = 120)
    private String descricao;

    @Column(nullable = false)
    private boolean obrigatorio;

    @Column(nullable = false)
    private boolean marcado;

    @Column(nullable = false)
    private int posicao;

    protected RespostaItem() {
    }

    RespostaItem(ChecklistPreenchido checklist, ItemChecklist item, boolean marcado) {
        this.checklist = checklist;
        this.itemChecklistId = item.getId();
        this.descricao = item.getDescricao();
        this.obrigatorio = item.isObrigatorio();
        this.posicao = item.getPosicao();
        this.marcado = marcado;
    }

    public Long getItemChecklistId() { return itemChecklistId; }
    public String getDescricao() { return descricao; }
    public boolean isObrigatorio() { return obrigatorio; }
    public boolean isMarcado() { return marcado; }
    public int getPosicao() { return posicao; }
}
