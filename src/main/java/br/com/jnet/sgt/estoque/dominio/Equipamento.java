package br.com.jnet.sgt.estoque.dominio;

import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.Cliente;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import jakarta.persistence.*;

import java.time.Instant;

/**
 * Equipamento rastreado pelo número de série. O campo {@code versao} (lock otimista)
 * impede que duas operações simultâneas movam o mesmo equipamento.
 */
@Entity
@Table(name = "equipamento")
public class Equipamento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tipo_item_id", nullable = false)
    private TipoItem tipoItem;

    @Column(name = "numero_serie", nullable = false, unique = true, length = 60)
    private String numeroSerie;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Local local;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "tecnico_id")
    private Tecnico tecnico;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cliente_id")
    private Cliente cliente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private EstadoEquipamento estado;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    @Version
    private Long versao;

    protected Equipamento() {
    }

    public static Equipamento novo(TipoItem tipo, String numeroSerie) {
        if (!tipo.isEquipamento()) {
            throw new RegraNegocioException(tipo.getNome() + " é controlado por quantidade, não por número de série");
        }
        Equipamento e = new Equipamento();
        e.tipoItem = tipo;
        e.numeroSerie = numeroSerie.strip().toUpperCase();
        e.local = Local.ALMOXARIFADO;
        e.estado = EstadoEquipamento.FUNCIONANDO;
        e.criadoEm = Instant.now();
        return e;
    }

    public void entregarAoTecnico(Tecnico t) {
        exigirLocal(Local.ALMOXARIFADO);
        if (estado == EstadoEquipamento.DEFEITO) {
            throw new RegraNegocioException("O equipamento " + numeroSerie + " está com defeito e não pode sair para campo");
        }
        if (!t.isAtivo()) {
            throw new RegraNegocioException("O técnico " + t.getNome() + " está inativo");
        }
        moverPara(Ponto.tecnico(t));
    }

    public void devolverAoAlmoxarifado() {
        exigirLocal(Local.TECNICO);
        moverPara(Ponto.ALMOXARIFADO);
    }

    public void instalarNoCliente(Cliente c, Tecnico responsavel) {
        if (local != Local.TECNICO || !tecnico.getId().equals(responsavel.getId())) {
            throw new RegraNegocioException("O equipamento " + numeroSerie + " não está com o técnico " + responsavel.getNome()
                    + " (está com " + pontoAtual().descricao() + ")");
        }
        if (estado == EstadoEquipamento.DEFEITO) {
            throw new RegraNegocioException("O equipamento " + numeroSerie + " está com defeito");
        }
        moverPara(Ponto.cliente(c));
    }

    public void retirarDoCliente(EstadoEquipamento estadoNaRetirada, Cliente esperado) {
        exigirLocal(Local.CLIENTE);
        if (esperado != null && !cliente.getId().equals(esperado.getId())) {
            throw new RegraNegocioException("O equipamento " + numeroSerie + " está instalado em outro cliente ("
                    + cliente.getNome() + ")");
        }
        this.estado = estadoNaRetirada;
        moverPara(Ponto.ALMOXARIFADO);
    }

    public Ponto pontoAtual() {
        return new Ponto(local, tecnico, cliente);
    }

    private void exigirLocal(Local esperado) {
        if (local != esperado) {
            throw new RegraNegocioException("O equipamento " + numeroSerie + " está com " + pontoAtual().descricao()
                    + ", e não no " + esperado.name().toLowerCase());
        }
    }

    private void moverPara(Ponto destino) {
        this.local = destino.local();
        this.tecnico = destino.tecnico();
        this.cliente = destino.cliente();
    }

    public Long getId() { return id; }
    public TipoItem getTipoItem() { return tipoItem; }
    public String getNumeroSerie() { return numeroSerie; }
    public Local getLocal() { return local; }
    public Tecnico getTecnico() { return tecnico; }
    public Cliente getCliente() { return cliente; }
    public EstadoEquipamento getEstado() { return estado; }
}
