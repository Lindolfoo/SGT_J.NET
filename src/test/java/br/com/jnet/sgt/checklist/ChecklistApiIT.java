package br.com.jnet.sgt.checklist;

import br.com.jnet.sgt.ApiITBase;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.awt.image.BufferedImage;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class ChecklistApiIT extends ApiITBase {

    private static final AtomicInteger SEQ = new AtomicInteger();

    String admin;
    String tecnico;
    long ordem;

    /** Cria uma ordem de instalação em andamento com um técnico novo. */
    @BeforeEach
    void ordemEmAndamento() throws Exception {
        admin = loginAdmin();
        String email = "tec" + SEQ.incrementAndGet() + "-" + System.nanoTime() + "@jnet.local";
        long tecnicoId = id(chamar(post("/api/tecnicos"), admin, """
                {"nome":"Técnico Checklist","telefone":"1190000","email":"%s","senha":"senha-forte"}
                """.formatted(email)));
        long cliente = id(chamar(post("/api/clientes"), admin, """
                {"nome":"Rita Campos","endereco":"Rua Nova, 33","telefone":"1191111","plano":"400 Mega"}
                """));
        ordem = id(chamar(post("/api/ordens"), admin, """
                {"clienteId":%d,"tipo":"INSTALACAO"}
                """.formatted(cliente)));
        chamar(post("/api/ordens/" + ordem + "/atribuicao"), admin, """
                {"tecnicoId":%d,"data":"%s","periodo":"MANHA"}
                """.formatted(tecnicoId, LocalDate.now()));
        tecnico = login(email, "senha-forte");
        chamar(post("/api/ordens/" + ordem + "/status"), tecnico, """
                {"status":"EM_ANDAMENTO"}
                """).andExpect(status().isOk());
    }

    @Test
    void naoConcluiSemChecklistCompletoEFoto() throws Exception {
        // Checklist em branco vem do modelo de instalação
        String json = consultar("/api/ordens/" + ordem + "/checklist", tecnico)
                .andExpect(jsonPath("$.preenchido").value(false))
                .andExpect(jsonPath("$.itens", hasSize(5)))
                .andExpect(jsonPath("$.itens[0].descricao").value("Fibra fusionada"))
                .andExpect(jsonPath("$.podeConcluir").value(false))
                .andReturn().getResponse().getContentAsString();
        List<Integer> itens = JsonPath.read(json, "$.itens[*].itemId");

        concluir().andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("Preencha e salve o checklist")))
                .andExpect(jsonPath("$.detail").value(containsString("pelo menos uma foto")));

        // Checklist incompleto: dois itens obrigatórios e o nome do cliente faltando
        chamar(put("/api/ordens/" + ordem + "/checklist"), tecnico, """
                {"itensMarcados":[%d,%d,%d],"sinalOpticoDbm":-21.3,"velocidadeMbps":402.5}
                """.formatted(itens.get(0), itens.get(1), itens.get(2)))
                .andExpect(jsonPath("$.preenchido").value(true))
                .andExpect(jsonPath("$.sinalForaDaFaixa").value(false))
                .andExpect(jsonPath("$.pendencias", hasSize(4)))
                .andExpect(jsonPath("$.pendencias[*]", hasItem("Item não conferido: Cliente orientado")));
        concluir().andExpect(status().isUnprocessableEntity());
        consultar("/api/ordens/" + ordem, admin).andExpect(jsonPath("$.status").value("EM_ANDAMENTO"));

        // Assinatura não conta como foto do serviço
        enviarFoto(ordem, tecnico, "ASSINATURA", imagemPng(400, 200)).andExpect(status().isCreated());
        chamar(put("/api/ordens/" + ordem + "/checklist"), tecnico, """
                {"itensMarcados":%s,"sinalOpticoDbm":-21.3,"velocidadeMbps":402.5,"nomeCliente":"Rita Campos"}
                """.formatted(itens)).andExpect(jsonPath("$.pendencias", contains("Envie pelo menos uma foto do serviço")));

        enviarFoto(ordem, tecnico, "CTO", imagemPng(1000, 800)).andExpect(status().isCreated());
        consultar("/api/ordens/" + ordem + "/checklist", tecnico)
                .andExpect(jsonPath("$.podeConcluir").value(true))
                .andExpect(jsonPath("$.totalFotos").value(1));

        concluir().andExpect(jsonPath("$.status").value("CONCLUIDA"));

        // Depois de concluída, nada muda e não há alerta (sinal dentro da faixa)
        chamar(put("/api/ordens/" + ordem + "/checklist"), tecnico, "{}").andExpect(status().isUnprocessableEntity());
        enviarFoto(ordem, tecnico, "OUTRA", imagemPng(10, 10)).andExpect(status().isUnprocessableEntity());
        consultar("/api/ordens/" + ordem + "/checklist", admin)
                .andExpect(jsonPath("$.nomeCliente").value("Rita Campos"))
                .andExpect(jsonPath("$.itens[*].marcado", everyItem(is(true))));
        consultar("/api/checklist/alertas?apenasPendentes=false", admin)
                .andExpect(jsonPath("$[?(@.ordemId == " + ordem + ")]", hasSize(0)));
    }

    @Test
    void fotoEComprimidaEGuardadaNoArmazenamento() throws Exception {
        byte[] original = imagemPng(4000, 3000);
        String json = enviarFoto(ordem, tecnico, "EQUIPAMENTO", original)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.largura").value(1600))
                .andExpect(jsonPath("$.altura").value(1200))
                .andReturn().getResponse().getContentAsString();
        long tamanho = ((Number) JsonPath.read(json, "$.tamanhoBytes")).longValue();
        String url = JsonPath.read(json, "$.url");
        assertThat(tamanho).isLessThan(original.length);

        byte[] baixado = consultar(url, admin)
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andReturn().getResponse().getContentAsByteArray();
        BufferedImage img = ImageIO.read(new ByteArrayInputStream(baixado));
        assertThat(img.getWidth()).isEqualTo(1600);
        assertThat(baixado).hasSize((int) tamanho);

        // Arquivo que não é imagem
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart("/api/ordens/" + ordem + "/fotos")
                        .file(new org.springframework.mock.web.MockMultipartFile("arquivo", "x.txt", "text/plain", "oi".getBytes()))
                        .param("tipo", "CTO").header("Authorization", "Bearer " + tecnico))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.detail").value(containsString("JPEG ou PNG")));

        // Remoção
        long fotoId = ((Number) JsonPath.read(json, "$.id")).longValue();
        mvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/ordens/" + ordem + "/fotos/" + fotoId).header("Authorization", "Bearer " + tecnico))
                .andExpect(status().isNoContent());
        consultar("/api/ordens/" + ordem + "/fotos", tecnico).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void sinalForaDaFaixaGeraAlertaAoConcluir() throws Exception {
        chamar(put("/api/checklist/faixa-sinal"), admin, """
                {"minimoDbm":-25,"maximoDbm":-8}
                """).andExpect(jsonPath("$.minimoDbm").value(-25));

        prepararConclusao(ordem, tecnico);
        String json = consultar("/api/ordens/" + ordem + "/checklist", tecnico).andReturn().getResponse().getContentAsString();
        List<Integer> itens = JsonPath.read(json, "$.itens[*].itemId");
        chamar(put("/api/ordens/" + ordem + "/checklist"), tecnico, """
                {"itensMarcados":%s,"sinalOpticoDbm":-27.4,"velocidadeMbps":300,"nomeCliente":"Rita"}
                """.formatted(itens)).andExpect(jsonPath("$.sinalForaDaFaixa").value(true));
        concluir().andExpect(status().isOk());

        String alertas = consultar("/api/checklist/alertas", admin)
                .andExpect(jsonPath("$[?(@.ordemId == " + ordem + ")].sinalMedidoDbm").value(contains(-27.4)))
                .andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(alertas, "$[?(@.ordemId == " + ordem + ")].id");
        chamar(post("/api/checklist/alertas/" + ids.getFirst() + "/leitura"), admin, "")
                .andExpect(jsonPath("$.lidoPor").value("Administrador"));
        consultar("/api/checklist/alertas", admin)
                .andExpect(jsonPath("$[?(@.ordemId == " + ordem + ")]", hasSize(0)));

        chamar(put("/api/checklist/faixa-sinal"), admin, """
                {"minimoDbm":-27,"maximoDbm":-8}
                """);
    }

    @Test
    void administradorConfiguraModeloSemAlterarChecklistsAntigos() throws Exception {
        prepararConclusao(ordem, tecnico);
        concluir().andExpect(status().isOk());

        chamar(put("/api/checklist/modelos/INSTALACAO"), admin, """
                {"exigeMedicoes":true,"itens":[{"descricao":"Fibra fusionada","obrigatorio":true},
                 {"descricao":"Etiqueta na CTO","obrigatorio":true}]}
                """).andExpect(jsonPath("$.itens", hasSize(2)));

        // A ordem concluída continua mostrando os 5 itens respondidos
        consultar("/api/ordens/" + ordem + "/checklist", admin).andExpect(jsonPath("$.itens", hasSize(5)));

        chamar(put("/api/checklist/modelos/INSTALACAO"), admin, """
                {"exigeMedicoes":true,"itens":[{"descricao":"A","obrigatorio":true},{"descricao":"a","obrigatorio":false}]}
                """).andExpect(status().isUnprocessableEntity());
        chamar(put("/api/checklist/modelos/INSTALACAO"), tecnico, """
                {"exigeMedicoes":true,"itens":[{"descricao":"X","obrigatorio":true}]}
                """).andExpect(status().isForbidden());

        // Restaura o modelo padrão para os outros testes
        chamar(put("/api/checklist/modelos/INSTALACAO"), admin, """
                {"exigeMedicoes":true,"itens":[{"descricao":"Fibra fusionada","obrigatorio":true},
                 {"descricao":"Caixa (CTO) fechada","obrigatorio":true},{"descricao":"Roteador configurado","obrigatorio":true},
                 {"descricao":"Teste de velocidade feito","obrigatorio":true},{"descricao":"Cliente orientado","obrigatorio":true}]}
                """).andExpect(status().isOk());
    }

    @Test
    void outroTecnicoNaoVeNemPreenche() throws Exception {
        String email = "intruso-" + System.nanoTime() + "@jnet.local";
        chamar(post("/api/tecnicos"), admin, """
                {"nome":"Intruso","telefone":"1190000","email":"%s","senha":"senha-forte"}
                """.formatted(email)).andExpect(status().isCreated());
        String outro = login(email, "senha-forte");
        consultar("/api/ordens/" + ordem + "/checklist", outro).andExpect(status().isForbidden());
        enviarFoto(ordem, outro, "CTO", imagemPng(10, 10)).andExpect(status().isForbidden());
    }

    private org.springframework.test.web.servlet.ResultActions concluir() throws Exception {
        return chamar(post("/api/ordens/" + ordem + "/status"), tecnico, """
                {"status":"CONCLUIDA"}
                """);
    }
}
