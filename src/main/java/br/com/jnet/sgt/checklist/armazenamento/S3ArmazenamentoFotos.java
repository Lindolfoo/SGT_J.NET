package br.com.jnet.sgt.checklist.armazenamento;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

/** Implementação para qualquer serviço compatível com S3 (MinIO, AWS S3, Cloudflare R2...). */
@Component
class S3ArmazenamentoFotos implements ArmazenamentoFotos {

    private static final Logger log = LoggerFactory.getLogger(S3ArmazenamentoFotos.class);

    private final S3Client s3;
    private final String bucket;

    S3ArmazenamentoFotos(S3Client s3, ArmazenamentoProperties props) {
        this.s3 = s3;
        this.bucket = props.bucket();
    }

    /** Cria o bucket na primeira execução. */
    void garantirBucket() {
        try {
            s3.headBucket(b -> b.bucket(bucket));
        } catch (NoSuchBucketException e) {
            s3.createBucket(b -> b.bucket(bucket));
            log.info("Bucket {} criado", bucket);
        }
    }

    @Override
    public void salvar(String chave, byte[] conteudo, String contentType) {
        s3.putObject(b -> b.bucket(bucket).key(chave).contentType(contentType), RequestBody.fromBytes(conteudo));
    }

    @Override
    public byte[] ler(String chave) {
        return s3.getObjectAsBytes(b -> b.bucket(bucket).key(chave)).asByteArray();
    }

    @Override
    public void remover(String chave) {
        s3.deleteObject(b -> b.bucket(bucket).key(chave));
    }
}
