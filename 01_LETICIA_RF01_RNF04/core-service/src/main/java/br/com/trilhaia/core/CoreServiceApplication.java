package br.com.trilhaia.core;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * core-service: monolito MODULAR do negocio (RF01).
 * Modulos (pacotes coesos): colaborador, curso, shared. Cada modulo tem seu controller, servico e repositorio
 * e nao acessa o repositorio do outro.
 */
@SpringBootApplication
public class CoreServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(CoreServiceApplication.class, args);
    }
}
