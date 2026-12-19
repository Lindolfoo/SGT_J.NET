package br.com.jnet.sgt.estoque;

import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.estoque.dominio.*;
import br.com.jnet.sgt.ordens.dominio.Cliente;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EquipamentoTest {

    private final TipoItem onu = new TipoItem("ONU", CategoriaItem.EQUIPAMENTO, Unidade.UN, BigDecimal.TEN);
    private final TipoItem cabo = new TipoItem("Cabo drop", CategoriaItem.MATERIAL, Unidade.M, BigDecimal.ZERO);
    private final Tecnico joao = tecnico(1L, "João");
    private final Tecnico ana = tecnico(2L, "Ana");
    private final Cliente maria = cliente(1L, "Maria");

    @Test
    void percorreAlmoxarifadoTecnicoCliente() {
        Equipamento e = Equipamento.novo(onu, " abc123 ");
        assertThat(e.getNumeroSerie()).isEqualTo("ABC123");
        assertThat(e.getLocal()).isEqualTo(Local.ALMOXARIFADO);

        e.entregarAoTecnico(joao);
        assertThat(e.getLocal()).isEqualTo(Local.TECNICO);
        assertThat(e.getTecnico()).isSameAs(joao);

        e.instalarNoCliente(maria, joao);
        assertThat(e.getLocal()).isEqualTo(Local.CLIENTE);
        assertThat(e.getTecnico()).isNull();
        assertThat(e.getCliente()).isSameAs(maria);
    }

    @Test
    void naoSaiDuasVezesParaTecnicos() {
        Equipamento e = Equipamento.novo(onu, "X1");
        e.entregarAoTecnico(joao);
        assertThatThrownBy(() -> e.entregarAoTecnico(ana))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("técnico João");
    }

    @Test
    void tecnicoSoInstalaOQueEstaComEle() {
        Equipamento e = Equipamento.novo(onu, "X1");
        e.entregarAoTecnico(joao);
        assertThatThrownBy(() -> e.instalarNoCliente(maria, ana)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void retiradoComDefeitoNaoVoltaParaCampo() {
        Equipamento e = Equipamento.novo(onu, "X1");
        e.entregarAoTecnico(joao);
        e.instalarNoCliente(maria, joao);
        e.retirarDoCliente(EstadoEquipamento.DEFEITO, maria);

        assertThat(e.getLocal()).isEqualTo(Local.ALMOXARIFADO);
        assertThat(e.getEstado()).isEqualTo(EstadoEquipamento.DEFEITO);
        assertThatThrownBy(() -> e.entregarAoTecnico(joao)).hasMessageContaining("defeito");
    }

    @Test
    void naoRetiraDeOutroCliente() {
        Equipamento e = Equipamento.novo(onu, "X1");
        e.entregarAoTecnico(joao);
        e.instalarNoCliente(maria, joao);
        assertThatThrownBy(() -> e.retirarDoCliente(EstadoEquipamento.FUNCIONANDO, cliente(2L, "Pedro")))
                .hasMessageContaining("outro cliente");
    }

    @Test
    void materialNaoTemNumeroDeSerie() {
        assertThatThrownBy(() -> Equipamento.novo(cabo, "X1")).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void equipamentoSoPorUnidade() {
        assertThatThrownBy(() -> new TipoItem("Roteador", CategoriaItem.EQUIPAMENTO, Unidade.M, BigDecimal.ZERO))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void saldoNuncaFicaNegativo() {
        SaldoMaterial saldo = new SaldoMaterial(cabo, null);
        saldo.creditar(new BigDecimal("100"));
        saldo.debitar(new BigDecimal("40.5"));
        assertThat(saldo.getQuantidade()).isEqualByComparingTo("59.5");

        assertThatThrownBy(() -> saldo.debitar(new BigDecimal("60")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("disponível 59.5, solicitado 60 M");
        assertThat(saldo.getQuantidade()).isEqualByComparingTo("59.5");
    }

    private static Tecnico tecnico(long id, String nome) {
        Usuario u = new Usuario(nome, nome.toLowerCase() + "@jnet.local", "hash", Perfil.TECNICO);
        Tecnico t = new Tecnico(nome, "1199", u);
        ReflectionTestUtils.setField(t, "id", id);
        return t;
    }

    private static Cliente cliente(long id, String nome) {
        Cliente c = new Cliente(nome, "Rua X", "1199", "300 Mega");
        ReflectionTestUtils.setField(c, "id", id);
        return c;
    }
}
