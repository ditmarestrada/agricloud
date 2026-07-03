package es.upv.ditmar.agricloud.edge.sync;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class EdgeSyncApplication {

    public static void main(String[] args) {
        SpringApplication.run(EdgeSyncApplication.class, args);
    }

}
