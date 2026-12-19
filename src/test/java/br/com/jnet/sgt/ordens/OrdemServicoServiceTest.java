package br.com.jnet.sgt.ordens;

import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.ordens.dominio.*;
import br.com.jnet.sgt.ordens.dto.AlterarStatusRequest;
import br.com.jnet.sgt.ordens.dto.CancelarOrdemRequest;
import br.com.jnet.sgt.ordens.dto.MaterialUsado;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.ordens.repositorio.HistoricoStatusRepository;
import br.com.jnet.sgt.ordens.repositorio.OrdemServicoRepository;
import br.com.jnet.sgt.ordens.repositorio.TecnicoRepository;
import br.com.jnet.sgt.ordens.servico.ClienteService;
import br.com.jnet.sgt.ordens.servico.OrdemServicoService;
import br.com.jnet.sgt.ordens.servico.RequisitoConclusao;
import br.com.jnet.sgt.ordens.servico.TecnicoService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OrdemServicoServiceTest {

    @Mock OrdemServicoRepository ordens;
    @Mock HistoricoStatusRepository historicos;
    @Mock TecnicoRepository tecnicos;
    @Mock UsuarioRepository usuarios;
    @Mock ClienteService clienteService;
    @Mock TecnicoService tecnicoService;
    @Mock ApplicationEventPublisher eventos;
    @Mock RequisitoConclusao checklistCompleto;
    OrdemServicoService service;

    private static final long USUARIO_TECNICO = 10L;
    private static final long OUTRO_USUARIO = 20L;

    private OrdemServico ordem;

    @BeforeEach
    void setUp() {
        service = new OrdemServicoService(ordens, historicos, tecnicos, usuarios, clienteService, tecnicoService,
                eventos, List.of(checklistCompleto));
        Usuario usuario = new Usuario("João", "joao@jnet.local", "hash", Perfil.TECNICO);
        ReflectionTestUtils.setField(usuario, "id", USUARIO_TECNICO);
        Tecnico tecnico = new Tecnico("João", "11988880000", usuario);
        ordem = OrdemServico.abrir(new Cliente("Maria", "Rua A", "1199", "300 Mega"), TipoOrdem.INSTALACAO, null);
        ReflectionTestUtils.setField(ordem, "id", 1L);
        ordem.agendar(tecnico, LocalDate.now().plusDays(1), Periodo.MANHA);
        when(ordens.findById(1L)).thenReturn(Optional.of(ordem));
    }

    @Test
    void tecnicoAvancaStatusDaPropriaOrdemERegistraHistorico() {
        var quem = new UsuarioAutenticado(USUARIO_TECNICO, Perfil.TECNICO);

        var resposta = service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, "Cheguei"), quem);

        assertThat(resposta.status()).isEqualTo(StatusOrdem.EM_ANDAMENTO);
        ArgumentCaptor<HistoricoStatus> captor = ArgumentCaptor.forClass(HistoricoStatus.class);
        verify(historicos).save(captor.capture());
        assertThat(captor.getValue().getStatusAnterior()).isEqualTo(StatusOrdem.AGENDADA);
        assertThat(captor.getValue().getStatusNovo()).isEqualTo(StatusOrdem.EM_ANDAMENTO);
        assertThat(captor.getValue().getObservacao()).isEqualTo("Cheguei");
        verify(usuarios).getReferenceById(USUARIO_TECNICO);
    }

    @Test
    void tecnicoNaoMexeEmOrdemDeOutro() {
        var intruso = new UsuarioAutenticado(OUTRO_USUARIO, Perfil.TECNICO);

        assertThatThrownBy(() -> service.alterarStatus(1L,
                new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, null), intruso))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.AGENDADA);
        verify(historicos, never()).save(any());
    }

    @Test
    void adminPodeAvancarQualquerOrdem() {
        var admin = new UsuarioAutenticado(OUTRO_USUARIO, Perfil.ADMIN);
        service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, null), admin);
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.EM_ANDAMENTO);
    }

    @Test
    void conclusaoPublicaEventoComItensParaBaixaNoEstoque() {
        var quem = new UsuarioAutenticado(USUARIO_TECNICO, Perfil.TECNICO);
        service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, null), quem);
        verifyNoInteractions(eventos);

        service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.CONCLUIDA, null,
                List.of("ONU123"), List.of(), List.of(new MaterialUsado(5L, new BigDecimal("30")))), quem);

        ArgumentCaptor<OrdemConcluidaEvent> captor = ArgumentCaptor.forClass(OrdemConcluidaEvent.class);
        verify(eventos).publishEvent(captor.capture());
        assertThat(captor.getValue().ordem()).isSameAs(ordem);
        assertThat(captor.getValue().equipamentosInstalados()).containsExactly("ONU123");
        assertThat(captor.getValue().materiaisUsados()).hasSize(1);
    }

    @Test
    void requisitoNaoAtendidoImpedeConclusao() {
        var quem = new UsuarioAutenticado(USUARIO_TECNICO, Perfil.TECNICO);
        service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, null), quem);
        doThrow(new RegraNegocioException("Checklist incompleto")).when(checklistCompleto).verificar(ordem);

        assertThatThrownBy(() -> service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.CONCLUIDA, null), quem))
                .hasMessage("Checklist incompleto");
        assertThat(ordem.getStatus()).isEqualTo(StatusOrdem.EM_ANDAMENTO);
        verifyNoInteractions(eventos);
    }

    @Test
    void itensSoPodemSerInformadosNaConclusao() {
        var quem = new UsuarioAutenticado(USUARIO_TECNICO, Perfil.TECNICO);
        assertThatThrownBy(() -> service.alterarStatus(1L, new AlterarStatusRequest(StatusOrdem.EM_ANDAMENTO, null,
                List.of("ONU123"), List.of(), List.of()), quem))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void cancelamentoGuardaMotivoNoHistorico() {
        var admin = new UsuarioAutenticado(OUTRO_USUARIO, Perfil.ADMIN);

        service.cancelar(1L, new CancelarOrdemRequest("Cliente viajou"), admin);

        ArgumentCaptor<HistoricoStatus> captor = ArgumentCaptor.forClass(HistoricoStatus.class);
        verify(historicos).save(captor.capture());
        assertThat(captor.getValue().getStatusNovo()).isEqualTo(StatusOrdem.CANCELADA);
        assertThat(captor.getValue().getObservacao()).isEqualTo("Cliente viajou");
    }
}
