package es.upv.ditmar.agricloud.farm;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties
public class FarmServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FarmServiceApplication.class, args);
	}

}
