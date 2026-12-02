package br.com.trilhaia.training.config;

import br.com.trilhaia.training.application.port.out.TrainingEventPublisherPort;
import br.com.trilhaia.training.application.port.out.TrainingRepositoryPort;
import br.com.trilhaia.training.application.service.TrainingService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Composition root: e aqui (e so aqui) que o nucleo da aplicacao e ligado aos adaptadores.
 * O TrainingService fica livre de anotacoes do Spring.
 *
 * Um unico bean: ele implementa todas as portas de entrada, entao os adaptadores o recebem
 * injetando a interface do caso de uso que precisam (RequestTrainingUseCase, etc.).
 */
@Configuration
@EnableScheduling
public class BeanConfig {

    @Bean
    TrainingService trainingService(TrainingRepositoryPort repository, TrainingEventPublisherPort publisher) {
        return new TrainingService(repository, publisher);
    }
}
