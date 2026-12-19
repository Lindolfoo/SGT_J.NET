package br.com.jnet.sgt.web;

import br.com.jnet.sgt.comum.RecursoNaoEncontradoException;
import br.com.jnet.sgt.comum.RegraNegocioException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Nas telas, um erro de regra de negócio volta para a página de onde veio,
 * com a mensagem num aviso vermelho no topo, em vez de uma página de erro.
 */
@ControllerAdvice(basePackageClasses = ErrosTelas.class)
class ErrosTelas {

    @ExceptionHandler({RegraNegocioException.class, RecursoNaoEncontradoException.class, AccessDeniedException.class})
    String regra(RuntimeException e, HttpServletRequest req) {
        return voltarCom(e.getMessage(), req);
    }

    @ExceptionHandler({OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    String conflito(HttpServletRequest req) {
        return voltarCom("Outra pessoa alterou este registro ao mesmo tempo. Confira e tente de novo.", req);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    String arquivoGrande(HttpServletRequest req) {
        return voltarCom("A foto pode ter no máximo 15 MB.", req);
    }

    @ExceptionHandler(BindException.class)
    String validacao(BindException e, HttpServletRequest req) {
        FieldError campo = e.getFieldError();
        String msg = campo == null ? "Confira os dados informados."
                : "Confira o campo \"" + campo.getField() + "\": " + campo.getDefaultMessage();
        return voltarCom(msg, req);
    }

    /**
     * Volta para a página de origem com a mensagem. Em requisições HTMX, um redirect
     * seria seguido em segundo plano e a página inteira cairia dentro do trecho
     * atualizado; por isso o cabeçalho HX-Redirect pede ao navegador que recarregue.
     */
    private static String voltarCom(String mensagem, HttpServletRequest req) {
        String referer = req.getHeader("Referer");
        String origem = referer == null || referer.isBlank() ? "/" : referer;
        RequestContextUtils.getOutputFlashMap(req).put("erro", mensagem);
        if (req.getHeader("HX-Request") != null) {
            var resp = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes()).getResponse();
            RequestContextUtils.saveOutputFlashMap(origem, req, resp);
            resp.setHeader("HX-Redirect", origem);
            return "vazio";
        }
        return "redirect:" + origem;
    }
}
