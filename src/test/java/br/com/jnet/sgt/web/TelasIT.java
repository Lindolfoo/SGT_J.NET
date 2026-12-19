package br.com.jnet.sgt.web;

import br.com.jnet.sgt.ApiITBase;
import br.com.jnet.sgt.auth.UsuarioLogado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** As telas renderizam e cada perfil só entra na própria área. */
class TelasIT extends ApiITBase {

    @Autowired UsuarioRepository usuarios;

    @Test
    void visitanteVaiParaOLogin() throws Exception {
        mvc.perform(get("/escritorio")).andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("**/login"));
        mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(content().string(containsString("Entrar")));
    }

    @Test
    void loginPorFormularioLevaAAreaDoPerfil() throws Exception {
        mvc.perform(SecurityMockMvcRequestBuilders.formLogin("/login")
                        .userParameter("email").passwordParam("senha")
                        .user("admin@jnet.local").password("admin123"))
                .andExpect(redirectedUrl("/"));
    }

    @Test
    void escritorioRenderizaTodasAsTelas() throws Exception {
        var admin = UsuarioLogado.de(usuarios.findByEmailIgnoreCase("admin@jnet.local").orElseThrow());
        for (String tela : new String[]{"/escritorio", "/escritorio/ordens", "/escritorio/ordens/nova",
                "/escritorio/clientes", "/escritorio/tecnicos", "/escritorio/estoque"}) {
            mvc.perform(get(tela).with(user(admin))).andExpect(status().isOk());
        }
        mvc.perform(get("/").with(user(admin))).andExpect(redirectedUrl("/escritorio"));

        // Criar cliente pela tela leva ao detalhe com mensagem de sucesso
        mvc.perform(post("/escritorio/clientes").with(user(admin)).with(csrf())
                        .param("nome", "Cliente Tela").param("endereco", "Rua A, 1")
                        .param("telefone", "1190000").param("plano", "300 Mega"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("sucesso", containsString("Cliente Tela")));

        // Erro de regra volta para a página de origem com a mensagem
        mvc.perform(post("/escritorio/ordens/999999/cancelar").with(user(admin)).with(csrf())
                        .header("Referer", "/escritorio/ordens").param("motivo", "teste"))
                .andExpect(redirectedUrl("/escritorio/ordens"))
                .andExpect(flash().attribute("erro", containsString("não encontrad")));
    }

    @Test
    void tecnicoSoEntraNoCampo() throws Exception {
        String email = "tela-" + System.nanoTime() + "@jnet.local";
        chamar(post("/api/tecnicos"), loginAdmin(), """
                {"nome":"Técnico Tela","telefone":"1190000","email":"%s","senha":"senha-forte"}
                """.formatted(email)).andExpect(status().isCreated());
        var tecnico = UsuarioLogado.de(usuarios.findByEmailIgnoreCase(email).orElseThrow());

        mvc.perform(get("/campo/agenda").with(user(tecnico))).andExpect(status().isOk())
                .andExpect(content().string(containsString("Nenhum atendimento")));
        mvc.perform(get("/campo/estoque").with(user(tecnico))).andExpect(status().isOk());
        mvc.perform(get("/escritorio").with(user(tecnico))).andExpect(status().isForbidden());
    }
}
