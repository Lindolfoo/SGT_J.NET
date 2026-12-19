package br.com.jnet.sgt.checklist.servico;

import br.com.jnet.sgt.auth.UsuarioAutenticado;
import br.com.jnet.sgt.auth.UsuarioRepository;
import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import br.com.jnet.sgt.checklist.armazenamento.ArmazenamentoFotos;
import br.com.jnet.sgt.checklist.armazenamento.CompressorDeImagem;
import br.com.jnet.sgt.checklist.armazenamento.CompressorDeImagem.ImagemComprimida;
import br.com.jnet.sgt.checklist.dominio.Foto;
import br.com.jnet.sgt.checklist.dominio.TipoFoto;
import br.com.jnet.sgt.checklist.dto.FotoResponse;
import br.com.jnet.sgt.checklist.repositorio.FotoRepository;
import br.com.jnet.sgt.ordens.dominio.OrdemServico;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.UUID;

/**
 * Fotos do serviço: comprimidas no envio, guardadas no armazenamento S3 e só com os
 * metadados no banco. Se a transação falhar, o arquivo enviado é apagado.
 */
@Service
@Transactional
public class FotoService {

    private final FotoRepository fotos;
    private final UsuarioRepository usuarios;
    private final ArmazenamentoFotos armazenamento;
    private final CompressorDeImagem compressor;
    private final AcessoOrdem acesso;
    private final int maximoPorOrdem;

    public FotoService(FotoRepository fotos, UsuarioRepository usuarios, ArmazenamentoFotos armazenamento,
                       CompressorDeImagem compressor, AcessoOrdem acesso,
                       @Value("${app.fotos.maximo-por-ordem}") int maximoPorOrdem) {
        this.fotos = fotos;
        this.usuarios = usuarios;
        this.armazenamento = armazenamento;
        this.compressor = compressor;
        this.acesso = acesso;
        this.maximoPorOrdem = maximoPorOrdem;
    }

    public FotoResponse enviar(Long ordemId, TipoFoto tipo, byte[] conteudo, UsuarioAutenticado quem) {
        OrdemServico ordem = acesso.carregarParaEdicao(ordemId, quem);
        if (conteudo == null || conteudo.length == 0) {
            throw new RegraNegocioException("Envie um arquivo de imagem");
        }
        if (fotos.countByOrdemId(ordemId) >= maximoPorOrdem) {
            throw new RegraNegocioException("Limite de " + maximoPorOrdem + " fotos por ordem atingido");
        }
        ImagemComprimida imagem = compressor.comprimir(conteudo);
        String chave = "ordens/" + ordemId + "/" + tipo.name().toLowerCase() + "-" + UUID.randomUUID() + ".jpg";

        armazenamento.salvar(chave, imagem.conteudo(), ImagemComprimida.CONTENT_TYPE);
        aoFinalizar(false, () -> armazenamento.remover(chave));

        Foto foto = fotos.save(new Foto(ordem, tipo, chave, imagem.conteudo().length, imagem.largura(), imagem.altura(),
                usuarios.getReferenceById(quem.id())));
        return FotoResponse.de(foto);
    }

    @Transactional(readOnly = true)
    public List<FotoResponse> listar(Long ordemId, UsuarioAutenticado quem) {
        acesso.carregar(ordemId, quem);
        return fotos.findByOrdemIdOrderByCriadoEmAscIdAsc(ordemId).stream().map(FotoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public byte[] arquivo(Long ordemId, Long fotoId, UsuarioAutenticado quem) {
        acesso.carregar(ordemId, quem);
        return armazenamento.ler(obter(ordemId, fotoId).getChave());
    }

    public void remover(Long ordemId, Long fotoId, UsuarioAutenticado quem) {
        acesso.carregarParaEdicao(ordemId, quem);
        Foto foto = obter(ordemId, fotoId);
        fotos.delete(foto);
        aoFinalizar(true, () -> armazenamento.remover(foto.getChave()));
    }

    private Foto obter(Long ordemId, Long fotoId) {
        return fotos.findByIdAndOrdemId(fotoId, ordemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto", fotoId));
    }

    /** Executa a ação depois do commit ({@code aposCommit}) ou depois de um rollback. */
    private static void aoFinalizar(boolean aposCommit, Runnable acao) {
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if ((status == STATUS_COMMITTED) == aposCommit) {
                    acao.run();
                }
            }
        });
    }
}
