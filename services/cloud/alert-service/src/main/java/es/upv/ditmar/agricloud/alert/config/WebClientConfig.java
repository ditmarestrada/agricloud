package es.upv.ditmar.agricloud.alert.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

@Configuration
public class WebClientConfig {

    @Value("${services.device.url:http://device-service:8083}") 
    private String deviceServiceUrl;
    
    @Bean
    public WebClient apiDeviceClient() {
        return  WebClient.builder()
                .baseUrl(deviceServiceUrl)
                .build();
    }
}
