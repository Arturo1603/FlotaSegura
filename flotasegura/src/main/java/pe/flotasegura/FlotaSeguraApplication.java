package pe.flotasegura;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FlotaSeguraApplication {

    public static void main(String[] args) {
        System.out.println("FlotaSegura backend iniciado");
        SpringApplication.run(FlotaSeguraApplication.class, args);
    }
}
