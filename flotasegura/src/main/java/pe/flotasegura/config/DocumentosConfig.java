package pe.flotasegura.config;

import jakarta.servlet.MultipartConfigElement;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import pe.flotasegura.documento.service.DocumentoVehicularService;

@Configuration
public class DocumentosConfig {

    @Bean
    public MultipartConfigElement multipartConfigElement() {

        long maximo = DocumentoVehicularService.TAMANO_MAXIMO;

        return new MultipartConfigElement(
                "",
                maximo,
                maximo + 1024 * 1024,
                0
        );
    }
}