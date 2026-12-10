package br.com.chamados.config;

import java.time.Duration;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app")
public record AppProperties(Jwt jwt, Cors cors, Admin admin, Seguranca seguranca) {

    public record Jwt(String secret, Duration expiracao, String emissor) {
    }

    public record Cors(List<String> origensPermitidas) {

        public Cors {
            origensPermitidas = origensPermitidas == null ? List.of()
                    : origensPermitidas.stream().filter(o -> o != null && !o.isBlank()).toList();
        }
    }

    public record Admin(String nome, String cpf, String senha) {
    }

    public record Seguranca(int loginMaxTentativas, Duration loginBloqueio) {
    }
}
