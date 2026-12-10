package br.com.chamados.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import br.com.chamados.config.AppProperties;

/**
 * Proteção simples contra força bruta: após N falhas seguidas o CPF fica bloqueado por um tempo.
 * Fica em memória — suficiente para uma instância. Com várias instâncias, troque por Redis.
 */
@Component
public class LoginAttemptService {

    private record Tentativas(int falhas, Instant bloqueadoAte) {
    }

    private final Map<String, Tentativas> tentativas = new ConcurrentHashMap<>();
    private final int maxTentativas;
    private final Duration bloqueio;

    public LoginAttemptService(AppProperties props) {
        this.maxTentativas = props.seguranca().loginMaxTentativas();
        this.bloqueio = props.seguranca().loginBloqueio();
    }

    /** Retorna quanto tempo falta de bloqueio, ou Duration.ZERO se liberado. */
    public Duration tempoRestanteDeBloqueio(String chave) {
        Tentativas t = tentativas.get(chave);
        if (t == null || t.bloqueadoAte() == null) {
            return Duration.ZERO;
        }
        Duration restante = Duration.between(Instant.now(), t.bloqueadoAte());
        if (restante.isNegative() || restante.isZero()) {
            tentativas.remove(chave);
            return Duration.ZERO;
        }
        return restante;
    }

    public void registrarFalha(String chave) {
        tentativas.compute(chave, (k, atual) -> {
            int falhas = (atual == null ? 0 : atual.falhas()) + 1;
            Instant bloqueadoAte = falhas >= maxTentativas ? Instant.now().plus(bloqueio) : null;
            return new Tentativas(falhas, bloqueadoAte);
        });
    }

    public void registrarSucesso(String chave) {
        tentativas.remove(chave);
    }
}
