package es.upv.ditmar.agricloud.edge.sync.config;

import org.eclipse.paho.client.mqttv3.MqttConnectOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.annotation.ServiceActivator;
import org.springframework.integration.channel.DirectChannel;
import org.springframework.integration.mqtt.core.DefaultMqttPahoClientFactory;
import org.springframework.integration.mqtt.core.MqttPahoClientFactory;
import org.springframework.integration.mqtt.inbound.MqttPahoMessageDrivenChannelAdapter;
import org.springframework.integration.mqtt.outbound.MqttPahoMessageHandler;
import org.springframework.integration.mqtt.support.DefaultPahoMessageConverter;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;

@Configuration
public class MqttCloudConfig {

    @Value("${mqtt.broker.cloud.url}")
    private String brokerUrl;

    @Value("${mqtt.broker.cloud.username:}")
    private String username;

    @Value("${mqtt.broker.cloud.password:}")
    private String password;

    @Value("${mqtt.broker.cloud.client-id}")
    private String clientId;

    @Value("${mqtt.topics.cloud.ota-update}")
    private String otaUpdateTopic;

    @Value("${mqtt.topics.cloud.ota-deploy}")
    private String otaDeployTopic;

    @Bean
    public MqttPahoClientFactory mqttCloudClientFactory() {
        DefaultMqttPahoClientFactory factory = new DefaultMqttPahoClientFactory();
        MqttConnectOptions options = new MqttConnectOptions();
        options.setServerURIs(new String[]{brokerUrl});
        if (username != null && !username.isBlank()) {
            options.setUserName(username);
            options.setPassword(password.toCharArray());
        }
        options.setCleanSession(false);
        options.setAutomaticReconnect(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);
        factory.setConnectionOptions(options);
        return factory;
    }

    // ---- Canal entrada OTA ----

    @Bean
    public MessageChannel mqttCloudInputChannel() {
        return new DirectChannel();
    }

    @Bean
    public MqttPahoMessageDrivenChannelAdapter mqttCloudInboundAdapter(
            MqttPahoClientFactory mqttCloudClientFactory) {
        MqttPahoMessageDrivenChannelAdapter adapter =
                new MqttPahoMessageDrivenChannelAdapter(
                        clientId + "-sub", mqttCloudClientFactory,
                        otaUpdateTopic, otaDeployTopic);
        adapter.setCompletionTimeout(5000);
        adapter.setConverter(new DefaultPahoMessageConverter());
        adapter.setQos(1);
        adapter.setOutputChannel(mqttCloudInputChannel());
        return adapter;
    }

    // ---- Canal salida cloud ----

    @Bean
    public MessageChannel mqttCloudOutputChannel() {
        return new DirectChannel();
    }

    @Bean
    @ServiceActivator(inputChannel = "mqttCloudOutputChannel")
    public MessageHandler mqttCloudOutboundHandler(
            MqttPahoClientFactory mqttCloudClientFactory) {
        MqttPahoMessageHandler handler =
                new MqttPahoMessageHandler(clientId + "-pub", mqttCloudClientFactory);
        handler.setAsync(false);
        handler.setCompletionTimeout(8000);
        handler.setDefaultQos(1);
        return handler;
    }
}