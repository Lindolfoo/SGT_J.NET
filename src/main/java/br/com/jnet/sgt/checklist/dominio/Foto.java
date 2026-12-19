package br.com.jnet.sgt.checklist.dominio;

import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import jakarta.persistence.*;

import java.time.Instant;

/** Metadados da foto. O arquivo fica no armazenamento S3, identificado pela chave. */
@Entity
@Table(name = "foto")
public class Foto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ordem_servico_id", nullable = false)
    private OrdemServico ordem;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TipoFoto tipo;

    @Column(nullable = false, unique = true, length = 200)
    private String chave;

    @Column(name = "tamanho_bytes", nullable = false)
    private long tamanhoBytes;

    @Column(nullable = false)
    private int largura;

    @Column(nullable = false)
    private int altura;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enviado_por_id", nullable = false)
    private Usuario enviadoPor;

    @Column(name = "criado_em", nullable = false)
    private Instant criadoEm;

    protected Foto() {
    }

    public Foto(OrdemServico ordem, TipoFoto tipo, String chave, long tamanhoBytes, int largura, int altura,
                Usuario enviadoPor) {
        this.ordem = ordem;
        this.tipo = tipo;
        this.chave = chave;
        this.tamanhoBytes = tamanhoBytes;
        this.largura = largura;
        this.altura = altura;
        this.enviadoPor = enviadoPor;
        this.criadoEm = Instant.now();
    }

    public Long getId() { return id; }
    public OrdemServico getOrdem() { return ordem; }
    public TipoFoto getTipo() { return tipo; }
    public String getChave() { return chave; }
    public long getTamanhoBytes() { return tamanhoBytes; }
    public int getLargura() { return largura; }
    public int getAltura() { return altura; }
    public Usuario getEnviadoPor() { return enviadoPor; }
    public Instant getCriadoEm() { return criadoEm; }
}
