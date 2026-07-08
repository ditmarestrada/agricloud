package es.upv.ditmar.agricloud.simulator.sensor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;


@SpringBootApplication
@EnableScheduling
public class FieldSensorSimulatorApplication {

    public static void main(String[] args) {
        SpringApplication.run(FieldSensorSimulatorApplication.class, args);
    }

}
