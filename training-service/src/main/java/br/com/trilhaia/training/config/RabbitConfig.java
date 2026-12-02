package br.com.trilhaia.training.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.support.converter.DefaultJackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JavaTypeMapper;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Topologia RabbitMQ. As duas filas sao DURAVEIS e declaradas aqui, por quem produz as solicitacoes:
 * assim, mesmo que o servico de ML nunca tenha subido, as mensagens ficam guardadas no broker (RNF02).
 */
@Configuration
public class RabbitConfig {

    public static final String EXCHANGE = "trilha.events";

    public static final String REQUESTED_ROUTING_KEY = "training.requested";
    public static final String REQUESTED_QUEUE = "training.requested.q";

    public static final String STATUS_ROUTING_KEY = "training.status";
    public static final String STATUS_QUEUE = "training.status.q";

    @Bean
    TopicExchange trilhaExchange() {
        return new TopicExchange(EXCHANGE, true, false);
    }

    @Bean
    Queue trainingRequestedQueue() {
        return QueueBuilder.durable(REQUESTED_QUEUE).build();
    }

    @Bean
    Queue trainingStatusQueue() {
        return QueueBuilder.durable(STATUS_QUEUE).build();
    }

    @Bean
    Binding requestedBinding(Queue trainingRequestedQueue, TopicExchange trilhaExchange) {
        return BindingBuilder.bind(trainingRequestedQueue).to(trilhaExchange).with(REQUESTED_ROUTING_KEY);
    }

    @Bean
    Binding statusBinding(Queue trainingStatusQueue, TopicExchange trilhaExchange) {
        return BindingBuilder.bind(trainingStatusQueue).to(trilhaExchange).with(STATUS_ROUTING_KEY);
    }

    /**
     * JSON "puro": o tipo vem do parametro do @RabbitListener (INFERRED), nao de um header Java.
     * Isso permite que o servico Python (FastAPI) publique/consuma sem conhecer classes Java.
     */
    @Bean
    MessageConverter jsonMessageConverter(ObjectMapper objectMapper) {
        Jackson2JsonMessageConverter converter = new Jackson2JsonMessageConverter(objectMapper);
        DefaultJackson2JavaTypeMapper typeMapper = new DefaultJackson2JavaTypeMapper();
        typeMapper.setTypePrecedence(Jackson2JavaTypeMapper.TypePrecedence.INFERRED);
        typeMapper.setTrustedPackages("br.com.trilhaia.*");
        converter.setJavaTypeMapper(typeMapper);
        return converter;
    }
}
