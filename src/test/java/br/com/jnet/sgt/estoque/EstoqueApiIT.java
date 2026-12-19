package br.com.jnet.sgt.estoque;

import br.com.jnet.sgt.ApiITBase;
import br.com.jnet.sgt.estoque.repositorio.MovimentacaoRepository;
import br.com.jnet.sgt.estoque.repositorio.SaldoMaterialRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fluxo do estoque, da compra à instalação no cliente pela conclusão da ordem. */
class EstoqueApiIT extends ApiITBase {

    @Autowired MovimentacaoRepository movimentacoes;
    @Autowired SaldoMaterialRepository saldos;
    @Autowired JdbcTemplate jdbc;

    @Test
    void daCompraAInstalacaoPelaConclusaoDaOrdem() throws Exception {
        String admin = loginAdmin();

        long onu = id(chamar(post("/api/estoque/tipos-item"), admin, """
                {"nome":"ONU GPON","categoria":"EQUIPAMENTO","unidade":"UN","estoqueMinimo":2}
                """).andExpect(status().isCreated()));
        long cabo = id(chamar(post("/api/estoque/tipos-item"), admin, """
                {"nome":"Cabo drop","categoria":"MATERIAL","unidade":"M","estoqueMinimo":100}
                """).andExpect(status().isCreated()));

        // Compra
        chamar(post("/api/estoque/entradas"), admin, """
                {"tipoItemId":%d,"numerosSerie":["onu-001","ONU-002","ONU-003"]}
                """.formatted(onu)).andExpect(status().isCreated()).andExpect(jsonPath("$", hasSize(3)));
        chamar(post("/api/estoque/entradas"), admin, """
                {"tipoItemId":%d,"quantidade":500}
                """.formatted(cabo)).andExpect(status().isCreated());
        chamar(post("/api/estoque/entradas"), admin, """
                {"tipoItemId":%d,"numerosSerie":["ONU-003"]}
                """.formatted(onu)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("ONU-003")));

        long tecnico = id(chamar(post("/api/tecnicos"), admin, """
                {"nome":"Carlos Melo","telefone":"11955550000","email":"carlos@jnet.local","senha":"senha-forte"}
                """));

        // Saída para o técnico
        chamar(post("/api/estoque/saidas"), admin, """
                {"tecnicoId":%d,"numerosSerie":["ONU-001","ONU-002"],"materiais":[{"tipoItemId":%d,"quantidade":200}]}
                """.formatted(tecnico, cabo)).andExpect(status().isCreated());
        // Saldo nunca negativo: só restam 300 m no almoxarifado
        chamar(post("/api/estoque/saidas"), admin, """
                {"tecnicoId":%d,"materiais":[{"tipoItemId":%d,"quantidade":400}]}
                """.formatted(tecnico, cabo)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("disponível 300")));
        // Número de série em um lugar por vez
        chamar(post("/api/estoque/saidas"), admin, """
                {"tecnicoId":%d,"numerosSerie":["ONU-001"]}
                """.formatted(tecnico)).andExpect(status().isUnprocessableEntity());

        consultar("/api/estoque/saldos", admin)
                .andExpect(jsonPath("$[?(@.nome=='ONU GPON')].almoxarifado").value(contains(1)))
                .andExpect(jsonPath("$[?(@.nome=='ONU GPON')].comTecnicos").value(contains(2)))
                .andExpect(jsonPath("$[?(@.nome=='Cabo drop')].almoxarifado").value(contains(300.0)));
        consultar("/api/estoque/alertas", admin)
                .andExpect(jsonPath("$[*].nome").value(contains("ONU GPON")));

        // Ordem de serviço executada pelo técnico
        long cliente = id(chamar(post("/api/clientes"), admin, """
                {"nome":"Lucia Prado","endereco":"Rua do Porto, 9","telefone":"11944440000","plano":"600 Mega"}
                """));
        long ordem = id(chamar(post("/api/ordens"), admin, """
                {"clienteId":%d,"tipo":"INSTALACAO"}
                """.formatted(cliente)));
        chamar(post("/api/ordens/" + ordem + "/atribuicao"), admin, """
                {"tecnicoId":%d,"data":"%s","periodo":"TARDE"}
                """.formatted(tecnico, LocalDate.now()));
        consultar("/api/ordens/agenda", admin).andExpect(status().isOk());

        String carlos = login("carlos@jnet.local", "senha-forte");
        chamar(post("/api/ordens/" + ordem + "/status"), carlos, """
                {"status":"EM_ANDAMENTO"}
                """).andExpect(status().isOk());

        prepararConclusao(ordem, carlos);

        // Equipamento que não está com o técnico: a conclusão inteira é desfeita
        chamar(post("/api/ordens/" + ordem + "/status"), carlos, """
                {"status":"CONCLUIDA","equipamentosInstalados":["ONU-003"],
                 "materiaisUsados":[{"tipoItemId":%d,"quantidade":30}]}
                """.formatted(cabo)).andExpect(status().isUnprocessableEntity());
        consultar("/api/ordens/" + ordem, admin).andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
        consultar("/api/estoque/meu-estoque", carlos)
                .andExpect(jsonPath("$.materiais[0].quantidade").value(200.0));

        // Conclusão válida: baixa automática
        chamar(post("/api/ordens/" + ordem + "/status"), carlos, """
                {"status":"CONCLUIDA","equipamentosInstalados":["onu-001"],
                 "materiaisUsados":[{"tipoItemId":%d,"quantidade":35.5}]}
                """.formatted(cabo)).andExpect(jsonPath("$.status").value("CONCLUIDA"));

        consultar("/api/estoque/meu-estoque", carlos)
                .andExpect(jsonPath("$.equipamentos[*].numeroSerie").value(contains("ONU-002")))
                .andExpect(jsonPath("$.materiais[0].quantidade").value(164.5));
        consultar("/api/estoque/equipamentos?clienteId=" + cliente, admin)
                .andExpect(jsonPath("$.content[0].numeroSerie").value("ONU-001"))
                .andExpect(jsonPath("$.content[0].local").value("CLIENTE"));

        // Retirada com defeito: volta ao almoxarifado e não sai mais para campo
        chamar(post("/api/estoque/retiradas"), admin, """
                {"numeroSerie":"ONU-001","estado":"DEFEITO","observacao":"Queimou com raio"}
                """).andExpect(status().isCreated());
        chamar(post("/api/estoque/saidas"), admin, """
                {"tecnicoId":%d,"numerosSerie":["ONU-001"]}
                """.formatted(tecnico)).andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("defeito")));

        // Rastreio completo do equipamento
        consultar("/api/estoque/equipamentos/onu-001/movimentacoes", admin)
                .andExpect(jsonPath("$[*].tipo").value(contains("ENTRADA_COMPRA", "SAIDA_TECNICO", "INSTALACAO", "RETIRADA")))
                .andExpect(jsonPath("$[2].destino").value("cliente Lucia Prado"))
                .andExpect(jsonPath("$[2].ordemServicoId").value(ordem))
                .andExpect(jsonPath("$[3].observacao").value("Retirado com defeito. Queimou com raio"));

        // O saldo guardado bate com o saldo recalculado a partir das movimentações
        assertThat(movimentacoes.saldoCalculadoNoAlmoxarifado(cabo))
                .isEqualByComparingTo(saldos.findByTipoItemIdAndTecnicoIsNull(cabo).orElseThrow().getQuantidade());
    }

    @Test
    void movimentacoesSaoImutaveisNoBanco() throws Exception {
        String admin = loginAdmin();
        long conector = id(chamar(post("/api/estoque/tipos-item"), admin, """
                {"nome":"Conector SC/APC","categoria":"MATERIAL","unidade":"UN","estoqueMinimo":0}
                """));
        chamar(post("/api/estoque/entradas"), admin, """
                {"tipoItemId":%d,"quantidade":50}
                """.formatted(conector)).andExpect(status().isCreated());

        assertThatThrownBy(() -> jdbc.update("update movimentacao set quantidade = 1 where tipo_item_id = ?", conector))
                .hasMessageContaining("imutáveis");
        assertThatThrownBy(() -> jdbc.update("delete from movimentacao where tipo_item_id = ?", conector))
                .hasMessageContaining("imutáveis");
    }

    @Test
    void tecnicoNaoMovimentaEstoque() throws Exception {
        String admin = loginAdmin();
        chamar(post("/api/tecnicos"), admin, """
                {"nome":"Bruno Dias","telefone":"11933330000","email":"bruno@jnet.local","senha":"senha-forte"}
                """);
        String bruno = login("bruno@jnet.local", "senha-forte");
        chamar(post("/api/estoque/entradas"), bruno, """
                {"tipoItemId":1,"quantidade":10}
                """).andExpect(status().isForbidden());
        consultar("/api/estoque/saldos", bruno).andExpect(status().isForbidden());
        consultar("/api/estoque/meu-estoque", bruno).andExpect(status().isOk());
    }
}
