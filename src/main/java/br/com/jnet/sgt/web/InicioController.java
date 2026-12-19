package br.com.jnet.sgt.web;

import br.com.jnet.sgt.auth.Perfil;
import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioLogado;
import br.com.jnet.sgt.checklist.servico.FotoService;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.time.Duration;

@Controller
class InicioController {

    private final Environment env;
    private final FotoService fotos;

    InicioController(Environment env, FotoService fotos) {
        this.env = env;
        this.fotos = fotos;
    }

    @GetMapping("/login")
    String login(Model model) {
        model.addAttribute("demo", env.acceptsProfiles(Profiles.of("demo")));
        return "login";
    }

    /** Cada perfil tem a sua área: escritório para o administrador, campo para o técnico. */
    @GetMapping("/")
    String inicio(@AuthenticationPrincipal UsuarioLogado eu) {
        return eu.perfil() == Perfil.ADMIN ? "redirect:/escritorio" : "redirect:/campo";
    }

    @GetMapping(path = "/fotos/{ordemId}/{fotoId}", produces = MediaType.IMAGE_JPEG_VALUE)
    ResponseEntity<byte[]> foto(@PathVariable Long ordemId, @PathVariable Long fotoId,
                                @AuthenticationPrincipal UsuarioLogado eu) {
        UsuarioAutenticado quem = eu.autenticado();
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .body(fotos.arquivo(ordemId, fotoId, quem));
    }
}
