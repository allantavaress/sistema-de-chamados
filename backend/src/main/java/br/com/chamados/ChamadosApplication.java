package br.com.chamados;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ChamadosApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChamadosApplication.class, args);
    }
}
