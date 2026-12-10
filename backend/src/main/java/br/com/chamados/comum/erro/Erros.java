package br.com.chamados.comum.erro;

import org.springframework.http.HttpStatus;

/** Exceções de negócio da aplicação. Cada uma é convertida em um ProblemDetail pelo handler global. */
public final class Erros {

    private Erros() {
    }

    public abstract static class ErroAplicacao extends RuntimeException {

        private final HttpStatus status;
        private final String titulo;

        protected ErroAplicacao(HttpStatus status, String titulo, String mensagem) {
            super(mensagem);
            this.status = status;
            this.titulo = titulo;
        }

        public HttpStatus getStatus() {
            return status;
        }

        public String getTitulo() {
            return titulo;
        }
    }

    public static class NaoEncontrado extends ErroAplicacao {
        public NaoEncontrado(String mensagem) {
            super(HttpStatus.NOT_FOUND, "Não encontrado", mensagem);
        }
    }

    public static class RegraNegocio extends ErroAplicacao {
        public RegraNegocio(String mensagem) {
            super(HttpStatus.UNPROCESSABLE_CONTENT, "Operação não permitida", mensagem);
        }
    }

    public static class Conflito extends ErroAplicacao {
        public Conflito(String mensagem) {
            super(HttpStatus.CONFLICT, "Conflito", mensagem);
        }
    }

    public static class NaoAutenticado extends ErroAplicacao {
        public NaoAutenticado(String mensagem) {
            super(HttpStatus.UNAUTHORIZED, "Não autenticado", mensagem);
        }
    }

    public static class AcessoNegado extends ErroAplicacao {
        public AcessoNegado(String mensagem) {
            super(HttpStatus.FORBIDDEN, "Acesso negado", mensagem);
        }
    }

    public static class MuitasTentativas extends ErroAplicacao {
        public MuitasTentativas(String mensagem) {
            super(HttpStatus.TOO_MANY_REQUESTS, "Muitas tentativas", mensagem);
        }
    }
}
