package br.com.jnet.sgt.checklist.dominio;

import br.com.jnet.sgt.comum.RegraNegocioException;
import jakarta.persistence.*;

import java.math.BigDecimal;

/** Faixa aceitável de sinal óptico (dBm), configurável pela empresa. Linha única (id = 1). */
@Entity
@Table(name = "faixa_sinal")
public class FaixaSinal {

    public static final short ID = 1;

    @Id
    private Short id;

    @Column(name = "minimo_dbm", nullable = false, precision = 5, scale = 2)
    private BigDecimal minimoDbm;

    @Column(name = "maximo_dbm", nullable = false, precision = 5, scale = 2)
    private BigDecimal maximoDbm;

    protected FaixaSinal() {
    }

    public FaixaSinal(BigDecimal minimoDbm, BigDecimal maximoDbm) {
        this.id = ID;
        alterar(minimoDbm, maximoDbm);
    }

    public void alterar(BigDecimal minimo, BigDecimal maximo) {
        if (minimo.compareTo(maximo) >= 0) {
            throw new RegraNegocioException("O sinal mínimo precisa ser menor que o máximo");
        }
        this.minimoDbm = minimo;
        this.maximoDbm = maximo;
    }

    public boolean aceita(BigDecimal sinal) {
        return sinal.compareTo(minimoDbm) >= 0 && sinal.compareTo(maximoDbm) <= 0;
    }

    public BigDecimal getMinimoDbm() { return minimoDbm; }
    public BigDecimal getMaximoDbm() { return maximoDbm; }
}
