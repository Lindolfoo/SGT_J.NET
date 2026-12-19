package br.com.jnet.sgt.checklist;

import br.com.jnet.sgt.checklist.armazenamento.CompressorDeImagem;
import br.com.jnet.sgt.comum.RegraNegocioException;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CompressorDeImagemTest {

    private final CompressorDeImagem compressor = new CompressorDeImagem(1600, 0.8f);

    @Test
    void reduzMantendoProporcaoEGravaJpeg() throws Exception {
        var r = compressor.comprimir(png(3000, 4000, BufferedImage.TYPE_INT_RGB));
        assertThat(r.largura()).isEqualTo(1200);
        assertThat(r.altura()).isEqualTo(1600);
        BufferedImage lida = ImageIO.read(new ByteArrayInputStream(r.conteudo()));
        assertThat(lida.getHeight()).isEqualTo(1600);
        assertThat(r.conteudo()[0]).isEqualTo((byte) 0xFF); // marcador JPEG
        assertThat(r.conteudo()[1]).isEqualTo((byte) 0xD8);
    }

    @Test
    void naoAumentaImagemPequenaEAceitaTransparencia() throws Exception {
        var r = compressor.comprimir(png(300, 200, BufferedImage.TYPE_INT_ARGB));
        assertThat(r.largura()).isEqualTo(300);
        assertThat(r.altura()).isEqualTo(200);
    }

    @Test
    void recusaArquivoQueNaoEImagem() {
        assertThatThrownBy(() -> compressor.comprimir("não é imagem".getBytes()))
                .isInstanceOf(RegraNegocioException.class);
    }

    private static byte[] png(int w, int h, int tipo) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(w, h, tipo), "png", out);
        return out.toByteArray();
    }
}
