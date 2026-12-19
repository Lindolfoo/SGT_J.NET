package br.com.jnet.sgt.estoque;

import br.com.jnet.sgt.TestcontainersConfig;
import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.Usuario;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.estoque.dominio.*;
import br.com.jnet.sgt.estoque.repositorio.EquipamentoRepository;
import br.com.jnet.sgt.estoque.repositorio.SaldoMaterialRepository;
import br.com.jnet.sgt.estoque.repositorio.TipoItemRepository;
import br.com.jnet.sgt.ordens.dominio.Tecnico;
import br.com.jnet.sgt.ordens.repositorio.TecnicoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Duas operações simultâneas sobre o mesmo item: a segunda a gravar é recusada pelo
 * versionamento otimista do JPA (@Version), em vez de sobrescrever a primeira.
 * As transações são intercaladas de forma determinística com REQUIRES_NEW.
 */
@SpringBootTest
@Import(TestcontainersConfig.class)
class ConcorrenciaEstoqueIT {

    @Autowired PlatformTransactionManager txManager;
    @Autowired TipoItemRepository tipos;
    @Autowired EquipamentoRepository equipamentos;
    @Autowired SaldoMaterialRepository saldos;
    @Autowired TecnicoRepository tecnicos;
    @Autowired UsuarioRepository usuarios;

    TransactionTemplate txA;
    TransactionTemplate txB;
    Long tecnico1;
    Long tecnico2;

    @BeforeEach
    void setUp() {
        txA = new TransactionTemplate(txManager);
        txB = new TransactionTemplate(txManager);
        txB.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        String sufixo = String.valueOf(System.nanoTime());
        tecnico1 = criarTecnico("t1-" + sufixo);
        tecnico2 = criarTecnico("t2-" + sufixo);
    }

    @Test
    void duasSaidasDoMesmoEquipamentoNaoPassam() {
        String serie = "CONC-" + System.nanoTime();
        txA.executeWithoutResult(s -> {
            TipoItem roteador = tipos.save(new TipoItem("Roteador " + serie, CategoriaItem.EQUIPAMENTO, Unidade.UN, BigDecimal.ZERO));
            equipamentos.save(Equipamento.novo(roteador, serie));
        });

        assertThatThrownBy(() -> txA.executeWithoutResult(s -> {
            Equipamento visaoA = equipamentos.findByNumeroSerie(serie).orElseThrow();
            // Outra requisição entrega o mesmo equipamento e grava primeiro
            txB.executeWithoutResult(s2 -> equipamentos.findByNumeroSerie(serie).orElseThrow()
                    .entregarAoTecnico(tecnicos.findById(tecnico1).orElseThrow()));
            // Esta ainda vê o equipamento no almoxarifado e tenta entregá-lo a outro técnico
            visaoA.entregarAoTecnico(tecnicos.findById(tecnico2).orElseThrow());
        })).isInstanceOf(OptimisticLockingFailureException.class);

        Equipamento gravado = txA.execute(s -> {
            Equipamento e = equipamentos.findByNumeroSerie(serie).orElseThrow();
            e.getTecnico().getNome();
            return e;
        });
        assertThat(gravado.getTecnico().getId()).isEqualTo(tecnico1);
    }

    @Test
    void duasSaidasDoMesmoSaldoNaoPassam() {
        Long saldoId = txA.execute(s -> {
            TipoItem cabo = tipos.save(new TipoItem("Cabo " + System.nanoTime(), CategoriaItem.MATERIAL, Unidade.M, BigDecimal.ZERO));
            SaldoMaterial saldo = new SaldoMaterial(cabo, null);
            saldo.creditar(new BigDecimal("100"));
            return saldos.save(saldo).getId();
        });

        // Cada uma sozinha caberia no saldo (80 de 100); juntas deixariam o saldo negativo
        assertThatThrownBy(() -> txA.executeWithoutResult(s -> {
            SaldoMaterial visaoA = saldos.findById(saldoId).orElseThrow();
            txB.executeWithoutResult(s2 -> saldos.findById(saldoId).orElseThrow().debitar(new BigDecimal("80")));
            visaoA.debitar(new BigDecimal("80"));
        })).isInstanceOf(OptimisticLockingFailureException.class);

        assertThat(saldos.findById(saldoId).orElseThrow().getQuantidade()).isEqualByComparingTo("20");
    }

    private Long criarTecnico(String login) {
        return txA.execute(s -> {
            Usuario u = usuarios.save(new Usuario(login, login + "@jnet.local", "hash", Perfil.TECNICO));
            return tecnicos.save(new Tecnico(login, "1199", u)).getId();
        });
    }
}
