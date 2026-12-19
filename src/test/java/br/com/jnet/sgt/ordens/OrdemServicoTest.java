package br.com.jnet.sgt.ordens;

import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.dominio.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrdemServicoTest {

    private final Cliente cliente = new Cliente("Maria", "Rua A, 10", "11999990000", "300 Mega");
    private final Tecnico tecnico = new Tecnico("João", "11988880000",
            new Usuario("João", "joao@jnet.local", "hash", Perfil.TECNICO));
    private final LocalDate amanha = LocalDate.now().plusDays(1);

    private OrdemServico ordemConcluida() {
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.INSTALACAO, null);
        o.agendar(tecnico, amanha, Periodo.MANHA);
        o.avancarExecucao(StatusOrdem.EM_ANDAMENTO);
        o.avancarExecucao(StatusOrdem.CONCLUIDA);
        return o;
    }

    @Test
    void percorreOCicloCompleto() {
        assertThat(ordemConcluida().getStatus()).isEqualTo(StatusOrdem.CONCLUIDA);
    }

    @Test
    void naoIniciaSemEstarAgendada() {
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.MANUTENCAO, null);
        assertThatThrownBy(() -> o.avancarExecucao(StatusOrdem.EM_ANDAMENTO))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("ABERTA");
    }

    @Test
    void permiteReagendar() {
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.MANUTENCAO, null);
        o.agendar(tecnico, amanha, Periodo.MANHA);
        o.agendar(tecnico, amanha.plusDays(1), Periodo.TARDE);
        assertThat(o.getDataAgendada()).isEqualTo(amanha.plusDays(1));
        assertThat(o.getPeriodo()).isEqualTo(Periodo.TARDE);
    }

    @Test
    void naoAgendaParaTecnicoInativo() {
        tecnico.atualizar("João", "11988880000", false);
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.MANUTENCAO, null);
        assertThatThrownBy(() -> o.agendar(tecnico, amanha, Periodo.MANHA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("inativo");
    }

    @Test
    void cancelamentoExigeMotivo() {
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.RETIRADA, null);
        assertThatThrownBy(() -> o.cancelar("  ")).isInstanceOf(RegraNegocioException.class);
        o.cancelar("Cliente desistiu");
        assertThat(o.getStatus()).isEqualTo(StatusOrdem.CANCELADA);
        assertThat(o.getMotivoCancelamento()).isEqualTo("Cliente desistiu");
    }

    @Test
    void concluidaNaoPodeSerCanceladaNemReagendada() {
        OrdemServico o = ordemConcluida();
        assertThatThrownBy(() -> o.cancelar("tarde demais")).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> o.agendar(tecnico, amanha, Periodo.TARDE)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void reaberturaGeraNovaOrdemLigadaAAnterior() {
        OrdemServico original = ordemConcluida();
        OrdemServico nova = original.reabrir("Sem sinal depois da instalação");

        assertThat(original.getStatus()).isEqualTo(StatusOrdem.CONCLUIDA);
        assertThat(nova).isNotSameAs(original);
        assertThat(nova.getStatus()).isEqualTo(StatusOrdem.ABERTA);
        assertThat(nova.getOrdemOrigem()).isSameAs(original);
        assertThat(nova.getCliente()).isSameAs(cliente);
    }

    @Test
    void soReabreOrdemConcluida() {
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.INSTALACAO, null);
        assertThatThrownBy(() -> o.reabrir(null)).isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void execucaoNaoAceitaCancelarNemAgendar() {
        OrdemServico o = OrdemServico.abrir(cliente, TipoOrdem.INSTALACAO, null);
        assertThatThrownBy(() -> o.avancarExecucao(StatusOrdem.CANCELADA)).isInstanceOf(RegraNegocioException.class);
        assertThatThrownBy(() -> o.avancarExecucao(StatusOrdem.AGENDADA)).isInstanceOf(RegraNegocioException.class);
    }
}
