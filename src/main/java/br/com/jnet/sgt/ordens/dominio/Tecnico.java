package br.com.jnet.sgt.ordens.dominio;

import br.com.jnet.sgt.auth.Usuario;
import jakarta.persistence.*;

@Entity
@Table(name = "tecnico")
public class Tecnico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, length = 30)
    private String telefone;

    @Column(nullable = false)
    private boolean ativo = true;

    /** Login usado pelo técnico no celular. */
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "usuario_id", nullable = false, unique = true)
    private Usuario usuario;

    protected Tecnico() {
    }

    public Tecnico(String nome, String telefone, Usuario usuario) {
        this.nome = nome;
        this.telefone = telefone;
        this.usuario = usuario;
    }

    public void atualizar(String nome, String telefone, boolean ativo) {
        this.nome = nome;
        this.telefone = telefone;
        this.ativo = ativo;
        usuario.setNome(nome);
        usuario.setAtivo(ativo);
    }

    public boolean pertenceAoUsuario(Long usuarioId) {
        return usuario.getId().equals(usuarioId);
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public String getTelefone() { return telefone; }
    public boolean isAtivo() { return ativo; }
    public Usuario getUsuario() { return usuario; }
}
