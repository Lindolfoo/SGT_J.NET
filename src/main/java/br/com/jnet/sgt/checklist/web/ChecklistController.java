package br.com.jnet.sgt.checklist.web;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.checklist.dominio.TipoFoto;
import br.com.jnet.sgt.checklist.dto.ChecklistResponse;
import br.com.jnet.sgt.checklist.dto.FotoResponse;
import br.com.jnet.sgt.checklist.dto.PreencherChecklistRequest;
import br.com.jnet.sgt.checklist.servico.ChecklistService;
import br.com.jnet.sgt.checklist.servico.FotoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

@Tag(name = "Checklist da ordem")
@RestController
@RequestMapping("/api/ordens/{ordemId}")
public class ChecklistController {

    private final ChecklistService checklists;
    private final FotoService fotos;

    public ChecklistController(ChecklistService checklists, FotoService fotos) {
        this.checklists = checklists;
        this.fotos = fotos;
    }

    @Operation(summary = "Checklist da ordem, com o que ainda falta para concluir")
    @GetMapping("/checklist")
    public ChecklistResponse visualizar(@PathVariable Long ordemId, @AuthenticationPrincipal Jwt jwt) {
        return checklists.visualizar(ordemId, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Salva o checklist (itens conferidos, sinal, velocidade, nome do cliente)")
    @PutMapping("/checklist")
    public ChecklistResponse preencher(@PathVariable Long ordemId, @Valid @RequestBody PreencherChecklistRequest r,
                                       @AuthenticationPrincipal Jwt jwt) {
        return checklists.preencher(ordemId, r, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Envia uma foto (JPEG ou PNG); ela é reduzida e regravada em JPEG")
    @PostMapping(path = "/fotos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public FotoResponse enviarFoto(@PathVariable Long ordemId, @RequestParam TipoFoto tipo,
                                   @RequestParam MultipartFile arquivo, @AuthenticationPrincipal Jwt jwt) throws IOException {
        return fotos.enviar(ordemId, tipo, arquivo.getBytes(), UsuarioAutenticado.de(jwt));
    }

    @GetMapping("/fotos")
    public List<FotoResponse> listarFotos(@PathVariable Long ordemId, @AuthenticationPrincipal Jwt jwt) {
        return fotos.listar(ordemId, UsuarioAutenticado.de(jwt));
    }

    @Operation(summary = "Arquivo da foto (image/jpeg)")
    @GetMapping(path = "/fotos/{fotoId}/arquivo", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> arquivo(@PathVariable Long ordemId, @PathVariable Long fotoId,
                                          @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate())
                .body(fotos.arquivo(ordemId, fotoId, UsuarioAutenticado.de(jwt)));
    }

    @DeleteMapping("/fotos/{fotoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removerFoto(@PathVariable Long ordemId, @PathVariable Long fotoId, @AuthenticationPrincipal Jwt jwt) {
        fotos.remover(ordemId, fotoId, UsuarioAutenticado.de(jwt));
    }
}
