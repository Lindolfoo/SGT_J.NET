package br.com.jnet.sgt.checklist.dominio;

import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/** Itens que o técnico precisa conferir para cada tipo de ordem. */
@Entity
@Table(name = "modelo_checklist")
public class ModeloChecklist {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_ordem", nullable = false, unique = true, length = 30)
    private TipoOrdem tipoOrdem;

    /** Se exige sinal óptico e velocidade medidos. */
    @Column(name = "exige_medicoes", nullable = false)
    private boolean exigeMedicoes;

    @OneToMany(mappedBy = "modelo", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("posicao")
    private List<ItemChecklist> itens = new ArrayList<>();

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected ModeloChecklist() {
    }

    public ModeloChecklist(TipoOrdem tipoOrdem) {
        this.tipoOrdem = tipoOrdem;
        this.atualizadoEm = Instant.now();
    }

    public record NovoItem(String descricao, boolean obrigatorio) {
    }

    public void redefinir(boolean exigeMedicoes, List<NovoItem> novosItens) {
        this.exigeMedicoes = exigeMedicoes;
        itens.clear();
        int posicao = 1;
        for (NovoItem n : novosItens) {
            itens.add(new ItemChecklist(this, n.descricao().strip(), n.obrigatorio(), posicao++));
        }
        this.atualizadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public TipoOrdem getTipoOrdem() { return tipoOrdem; }
    public boolean isExigeMedicoes() { return exigeMedicoes; }
    public List<ItemChecklist> getItens() { return List.copyOf(itens); }
    public Instant getAtualizadoEm() { return atualizadoEm; }
}
