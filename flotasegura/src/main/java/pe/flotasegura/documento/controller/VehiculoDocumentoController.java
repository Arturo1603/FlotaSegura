package pe.flotasegura.documento.controller;

import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.dto.DocumentoVehicularResponse;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.service.DocumentoVehicularService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Documentos del vehículo", description = "Operaciones sobre los documentos de los vehículos.")
@RestController
@RequestMapping("/api/v1/vehiculos/{vehiculoId}/documentos")
public class VehiculoDocumentoController {

    private final DocumentoVehicularService documentoVehicularService;

    public VehiculoDocumentoController(DocumentoVehicularService documentoVehicularService) {
        this.documentoVehicularService = documentoVehicularService;
    }

    @Operation(
            summary = "Listar documentos de un vehículo",
            description = "Devuelve los documentos asociados a un vehículo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de documentos."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe.")
    })
    @GetMapping
    public List<DocumentoVehicularResponse> listar(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long vehiculoId) {
        return documentoVehicularService.listarPorVehiculo(vehiculoId).stream()
                .map(DocumentoVehicularResponse::from)
                .toList();
    }

    @Operation(
            summary = "Registrar un documento para un vehículo",
            description = "Crea un documento asociado a un vehículo existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Documento creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentoVehicularResponse registrar(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long vehiculoId,
            @Valid @RequestBody DocumentoVehicularRequest request) {
        DocumentoVehicular documento = documentoVehicularService.registrar(vehiculoId, request);
        return DocumentoVehicularResponse.from(documento);
    }
}
