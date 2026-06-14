package es.upv.ditmar.agricloud.telemetry.infrastructure.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Value("${rabbitmq.exchange}")
    private String exchangeName;

    @Value("${rabbitmq.routing-key.alert}")
    private String routingKeyAlert;

    @Value("${rabbitmq.routing-key.hourly}")
    private String routingKeyHourly;

    @Value("${rabbitmq.routing-key.daily}")
    private String routingKeyDaily;

    @Bean
    public TopicExchange telemetryExchange() {
        return new TopicExchange(exchangeName, true, false);
    }

    @Bean
    public Queue alertQueue() {
        return QueueBuilder.durable("telemetry.alert.queue").build();
    }

    @Bean
    public Queue hourlyQueue() {
        return QueueBuilder.durable("telemetry.hourly.queue").build();
    }

    @Bean
    public Queue dailyQueue() {
        return QueueBuilder.durable("telemetry.daily.queue").build();
    }

    @Bean
    public Binding alertBinding(Queue alertQueue, TopicExchange telemetryExchange) {
        return BindingBuilder.bind(alertQueue).to(telemetryExchange).with(routingKeyAlert);
    }

    @Bean
    public Binding hourlyBinding(Queue hourlyQueue, TopicExchange telemetryExchange) {
        return BindingBuilder.bind(hourlyQueue).to(telemetryExchange).with(routingKeyHourly);
    }

    @Bean
    public Binding dailyBinding(Queue dailyQueue, TopicExchange telemetryExchange) {
        return BindingBuilder.bind(dailyQueue).to(telemetryExchange).with(routingKeyDaily);
    }

    @Bean
    public Jackson2JsonMessageConverter messageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(messageConverter());
        return template;
    }
}
