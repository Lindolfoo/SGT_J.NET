package br.com.jnet.sgt.ordens.dominio;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "cliente")
public class Cliente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false)
    private String endereco;

    @Column(nullable = false, length = 30)
    private String telefone;

    @Column(nullable = false, length = 60)
    private String plano;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm = Instant.now();

    protected Cliente() {
    }

    public Cliente(String nome, String endereco, String telefone, String plano) {
        atualizar(nome, endereco, telefone, plano);
    }

    public void atualizar(String nome, String endereco, String telefone, String plano) {
        this.nome = nome;
        this.endereco = endereco;
        this.telefone = telefone;
        this.plano = plano;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getEndereco() { return endereco; }
    public String getTelefone() { return telefone; }
    public String getPlano() { return plano; }
    public Instant getCriadoEm() { return criadoEm; }
}
