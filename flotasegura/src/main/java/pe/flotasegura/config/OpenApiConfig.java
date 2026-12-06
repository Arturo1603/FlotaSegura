package pe.flotasegura.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI flotaSeguraOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("API FlotaSegura")
                        .version("1.0.0")
                        .description("API REST para la gestión del mantenimiento de flotas vehiculares de FlotaSegura.")
                        .contact(new Contact()
                                .name("Equipo de Desarrollo")
                                .email("soporte@flotasegura.com")))
                .servers(List.of(new Server()
                        .url("http://localhost:8080")
                        .description("Servidor local")))
                .tags(List.of(
                        new Tag()
                                .name("Roles")
                                .description("Operaciones sobre los roles del sistema."),
                        new Tag()
                                .name("Usuarios")
                                .description("Operaciones sobre los usuarios del sistema.")
                ));
    }
}
