package pe.flotasegura.common.dto;

import java.time.LocalDateTime;

public record ErrorResponse(
        LocalDateTime fechaHora,
        int estado,
        String error,
        String mensaje
) {
}
