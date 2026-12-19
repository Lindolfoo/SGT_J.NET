package br.com.jnet.sgt.checklist.armazenamento;

import br.com.jnet.sgt.comum.RegraNegocioException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

/**
 * Reduz a foto para caber em {@code lado-maximo-px} e regrava em JPEG.
 * Uma foto de celular de 4 MB costuma ficar com 200 a 400 KB.
 */
@Component
public class CompressorDeImagem {

    public record ImagemComprimida(byte[] conteudo, int largura, int altura) {
        public static final String CONTENT_TYPE = "image/jpeg";
    }

    private final int ladoMaximo;
    private final float qualidade;

    public CompressorDeImagem(@Value("${app.fotos.lado-maximo-px}") int ladoMaximo,
                              @Value("${app.fotos.qualidade-jpeg}") float qualidade) {
        this.ladoMaximo = ladoMaximo;
        this.qualidade = qualidade;
    }

    public ImagemComprimida comprimir(byte[] original) {
        BufferedImage imagem = ler(original);
        double escala = Math.min(1.0, (double) ladoMaximo / Math.max(imagem.getWidth(), imagem.getHeight()));
        int largura = Math.max(1, (int) Math.round(imagem.getWidth() * escala));
        int altura = Math.max(1, (int) Math.round(imagem.getHeight() * escala));

        // JPEG não tem transparência: desenha sobre fundo branco, já redimensionando
        BufferedImage rgb = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, largura, altura);
            g.drawImage(imagem, 0, 0, largura, altura, null);
        } finally {
            g.dispose();
        }
        return new ImagemComprimida(gravarJpeg(rgb), largura, altura);
    }

    private static BufferedImage ler(byte[] original) {
        try {
            BufferedImage imagem = ImageIO.read(new ByteArrayInputStream(original));
            if (imagem == null) {
                throw new RegraNegocioException("Formato de imagem não suportado. Envie JPEG ou PNG.");
            }
            return imagem;
        } catch (IOException e) {
            throw new RegraNegocioException("Não foi possível ler a imagem enviada");
        }
    }

    private byte[] gravarJpeg(BufferedImage imagem) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream saida = new ByteArrayOutputStream();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(saida)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(qualidade);
            writer.write(null, new IIOImage(imagem, null, null), param);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        } finally {
            writer.dispose();
        }
        return saida.toByteArray();
    }
}
