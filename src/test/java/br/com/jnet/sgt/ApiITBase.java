package br.com.jnet.sgt;

import com.jayway.jsonpath.JsonPath;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Base dos testes de API: PostgreSQL real (Testcontainers), Flyway e JWT de verdade. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
public abstract class ApiITBase {

    @Autowired protected MockMvc mvc;

    protected String loginAdmin() throws Exception {
        return login("admin@jnet.local", "admin123");
    }

    protected String login(String email, String senha) throws Exception {
        String json = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"senha\":\"%s\"}".formatted(email, senha)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    protected ResultActions chamar(MockHttpServletRequestBuilder req, String token, String corpo) throws Exception {
        return mvc.perform(req.header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    protected ResultActions consultar(String url, String token) throws Exception {
        return mvc.perform(get(url).header("Authorization", "Bearer " + token));
    }

    /** Preenche o checklist inteiro e envia uma foto, deixando a ordem pronta para concluir. */
    protected void prepararConclusao(long ordemId, String token) throws Exception {
        String checklist = consultar("/api/ordens/" + ordemId + "/checklist", token)
                .andReturn().getResponse().getContentAsString();
        List<Number> itens = JsonPath.read(checklist, "$.itens[*].itemId");
        String marcados = itens.stream().map(String::valueOf).collect(Collectors.joining(","));
        chamar(put("/api/ordens/" + ordemId + "/checklist"), token, """
                {"itensMarcados":[%s],"sinalOpticoDbm":-19.5,"velocidadeMbps":510,"nomeCliente":"Cliente Teste"}
                """.formatted(marcados)).andExpect(status().isOk());
        enviarFoto(ordemId, token, "CTO", imagemPng(800, 600)).andExpect(status().isCreated());
    }

    protected ResultActions enviarFoto(long ordemId, String token, String tipo, byte[] png) throws Exception {
        return mvc.perform(multipart("/api/ordens/" + ordemId + "/fotos")
                .file(new MockMultipartFile("arquivo", "foto.png", "image/png", png))
                .param("tipo", tipo)
                .header("Authorization", "Bearer " + token));
    }

    protected static byte[] imagemPng(int largura, int altura) throws IOException {
        BufferedImage img = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setPaint(new GradientPaint(0, 0, Color.BLUE, largura, altura, Color.ORANGE));
        g.fillRect(0, 0, largura, altura);
        g.dispose();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(img, "png", out);
        return out.toByteArray();
    }

    protected static long id(ResultActions r) throws Exception {
        return ((Number) JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id")).longValue();
    }
}
