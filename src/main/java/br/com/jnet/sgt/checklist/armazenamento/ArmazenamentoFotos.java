package br.com.jnet.sgt.checklist.armazenamento;

/** Onde os arquivos das fotos ficam guardados, fora do banco de dados. */
public interface ArmazenamentoFotos {

    void salvar(String chave, byte[] conteudo, String contentType);

    byte[] ler(String chave);

    void remover(String chave);
}
