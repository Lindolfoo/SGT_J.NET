package br.com.jnet.sgt.checklist;

import br.com.jnet.sgt.checklist.dominio.ChecklistPreenchido;
import br.com.jnet.sgt.checklist.dominio.FaixaSinal;
import br.com.jnet.sgt.checklist.dominio.ItemChecklist;
import br.com.jnet.sgt.checklist.dominio.ModeloChecklist;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.TipoOrdem;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ChecklistPreenchidoTest {

    @Test
    void listaOQueFaltaAteFicarCompleto() {
        ModeloChecklist modelo = new ModeloChecklist(TipoOrdem.INSTALACAO);
        modelo.redefinir(true, List.of(
                new ModeloChecklist.NovoItem("Fibra fusionada", true),
                new ModeloChecklist.NovoItem("Foto da fachada", false)));
        List<ItemChecklist> itens = modelo.getItens();
        ReflectionTestUtils.setField(itens.get(0), "id", 1L);
        ReflectionTestUtils.setField(itens.get(1), "id", 2L);

        ChecklistPreenchido c = new ChecklistPreenchido(null);
        c.preencher(modelo, Set.of(), null, null, "  ", null);
        assertThat(c.pendencias()).containsExactly(
                "Item não conferido: Fibra fusionada",
                "Informe o sinal óptico medido (dBm)",
                "Informe a velocidade testada (Mbps)",
                "Informe o nome do cliente que confirmou o atendimento");

        c.preencher(modelo, Set.of(1L), new BigDecimal("-20"), new BigDecimal("500"), "Maria", null);
        assertThat(c.pendencias()).isEmpty();
    }

    @Test
    void faixaDeSinal() {
        FaixaSinal faixa = new FaixaSinal(new BigDecimal("-27"), new BigDecimal("-8"));
        assertThat(faixa.aceita(new BigDecimal("-27"))).isTrue();
        assertThat(faixa.aceita(new BigDecimal("-19.5"))).isTrue();
        assertThat(faixa.aceita(new BigDecimal("-27.01"))).isFalse();
        assertThat(faixa.aceita(new BigDecimal("-7.9"))).isFalse();
        assertThatThrownBy(() -> faixa.alterar(new BigDecimal("-8"), new BigDecimal("-27")))
                .isInstanceOf(RegraNegocioException.class);
    }
}
