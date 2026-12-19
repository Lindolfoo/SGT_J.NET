package br.com.jnet.sgt.comum;

/** Operação recusada por violar uma regra de negócio (HTTP 422). */
public class RegraNegocioException extends RuntimeException {
    public RegraNegocioException(String mensagem) {
        super(mensagem);
    }
}
