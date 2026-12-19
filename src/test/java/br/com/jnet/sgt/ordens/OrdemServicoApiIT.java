package br.com.jnet.sgt.ordens;

import br.com.jnet.sgt.TestcontainersConfig;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Fluxo completo contra um PostgreSQL real (Testcontainers), com migrações Flyway e JWT. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class OrdemServicoApiIT {

    @Autowired MockMvc mvc;

    @Test
    void fluxoDoEscritorioAoTecnico() throws Exception {
        String admin = login("admin@jnet.local", "admin123");
        String hoje = LocalDate.now().toString();

        long clienteId = id(chamar(post("/api/clientes"), admin, """
                {"nome":"Maria Souza","endereco":"Rua das Flores, 120","telefone":"11999990000","plano":"500 Mega"}
                """).andExpect(status().isCreated()));

        long tecnicoId = id(chamar(post("/api/tecnicos"), admin, """
                {"nome":"João Lima","telefone":"11988880000","email":"joao@jnet.local","senha":"senha-forte"}
                """).andExpect(status().isCreated()));
        chamar(post("/api/tecnicos"), admin, """
                {"nome":"Ana Reis","telefone":"11977770000","email":"ana@jnet.local","senha":"senha-forte"}
                """).andExpect(status().isCreated());

        long ordemId = id(chamar(post("/api/ordens"), admin, """
                {"clienteId":%d,"tipo":"INSTALACAO","descricao":"Instalação 500 Mega"}
                """.formatted(clienteId)).andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABERTA")));

        chamar(post("/api/ordens/" + ordemId + "/atribuicao"), admin, """
                {"tecnicoId":%d,"data":"%s","periodo":"MANHA"}
                """.formatted(tecnicoId, hoje))
                .andExpect(jsonPath("$.status").value("AGENDADA"))
                .andExpect(jsonPath("$.tecnicoNome").value("João Lima"));

        // O técnico vê a ordem na agenda do dia
        String joao = login("joao@jnet.local", "senha-forte");
        mvc.perform(get("/api/ordens/minha-agenda").header("Authorization", "Bearer " + joao))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].clienteEndereco").value("Rua das Flores, 120"));

        // Técnico não cria ordens nem mexe em ordens de outro técnico
        chamar(post("/api/ordens"), joao, """
                {"clienteId":%d,"tipo":"MANUTENCAO"}
                """.formatted(clienteId)).andExpect(status().isForbidden());
        String ana = login("ana@jnet.local", "senha-forte");
        chamar(post("/api/ordens/" + ordemId + "/status"), ana, """
                {"status":"EM_ANDAMENTO"}
                """).andExpect(status().isForbidden());

        // Execução pelo técnico responsável
        chamar(post("/api/ordens/" + ordemId + "/status"), joao, """
                {"status":"EM_ANDAMENTO","observacao":"No local"}
                """).andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));
        chamar(post("/api/ordens/" + ordemId + "/status"), joao, """
                {"status":"CONCLUIDA"}
                """).andExpect(jsonPath("$.status").value("CONCLUIDA"));

        // Concluída não pode ser cancelada; reabrir cria uma nova ordem ligada
        chamar(post("/api/ordens/" + ordemId + "/cancelamento"), admin, """
                {"motivo":"teste"}
                """).andExpect(status().isUnprocessableEntity());
        chamar(post("/api/ordens/" + ordemId + "/reabertura"), admin, "{}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ABERTA"))
                .andExpect(jsonPath("$.ordemOrigemId").value(ordemId));

        // Histórico registra cada mudança com o autor
        mvc.perform(get("/api/ordens/" + ordemId + "/historico").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[2].alteradoPor").value("João Lima"))
                .andExpect(jsonPath("$[3].statusNovo").value("CONCLUIDA"));

        // Histórico do cliente e filtros
        mvc.perform(get("/api/clientes/" + clienteId + "/ordens").header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.content", hasSize(2)));
        mvc.perform(get("/api/ordens").param("status", "CONCLUIDA").param("tecnicoId", String.valueOf(tecnicoId))
                        .header("Authorization", "Bearer " + admin))
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.page.totalElements").value(1));
    }

    @Test
    void cancelamentoSemMotivoERecusado() throws Exception {
        String admin = login("admin@jnet.local", "admin123");
        long clienteId = id(chamar(post("/api/clientes"), admin, """
                {"nome":"Pedro","endereco":"Av. Central, 5","telefone":"1190000","plano":"300 Mega"}
                """));
        long ordemId = id(chamar(post("/api/ordens"), admin, """
                {"clienteId":%d,"tipo":"RETIRADA"}
                """.formatted(clienteId)));

        chamar(post("/api/ordens/" + ordemId + "/cancelamento"), admin, """
                {"motivo":""}
                """).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.motivo").exists());
    }

    @Test
    void semTokenRetorna401() throws Exception {
        mvc.perform(get("/api/ordens")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"admin@jnet.local\",\"senha\":\"errada\"}"))
                .andExpect(status().isUnauthorized());
    }

    private String login(String email, String senha) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private ResultActions chamar(org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder req,
                                 String token, String corpo) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private static long id(ResultActions r) throws Exception {
        return ((Number) JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }
}
