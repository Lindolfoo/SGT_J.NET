package br.com.jnet.sgt.checklist.dto;

import br.com.jnet.sgt.checklist.dominio.Foto;
import br.com.jnet.sgt.checklist.dominio.TipoFoto;

import java.time.Instant;

public record FotoResponse(Long id, TipoFoto tipo, long tamanhoBytes, int largura, int altura,
                           String enviadoPor, Instant criadoEm, String url) {

    public static FotoResponse de(Foto f) {
        return new FotoResponse(f.getId(), f.getTipo(), f.getTamanhoBytes(), f.getLargura(), f.getAltura(),
                f.getEnviadoPor().getNome(), f.getCriadoEm(),
                "/api/ordens/" + f.getOrdem().getId() + "/fotos/" + f.getId() + "/arquivo");
    }
}
