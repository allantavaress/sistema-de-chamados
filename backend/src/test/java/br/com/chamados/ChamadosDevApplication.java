package br.com.chamados;

import org.springframework.boot.SpringApplication;

/**
 * Roda a aplicação localmente SEM precisar instalar PostgreSQL ou Docker:
 *
 * <pre>
 *   ./mvnw spring-boot:test-run
 * </pre>
 *
 * Usa um PostgreSQL embutido (os dados somem ao parar) e carrega os dados de demonstração.
 */
public class ChamadosDevApplication {

    public static void main(String[] args) {
        SpringApplication.from(ChamadosApplication::main)
                .with(EmbeddedPostgresConfig.class)
                .withAdditionalProfiles("demo")
                .run(args);
    }
}
