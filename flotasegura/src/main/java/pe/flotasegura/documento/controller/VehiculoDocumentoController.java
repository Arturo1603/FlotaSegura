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
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.file.Path;
import java.util.List;

@Tag(name = "Documentos del vehículo",
        description = "Operaciones sobre los documentos de los vehículos.")
@RestController
@RequestMapping("/api/v1/vehiculos/{vehiculoId}/documentos")
public class VehiculoDocumentoController {

    private final DocumentoVehicularService documentoVehicularService;

    public VehiculoDocumentoController(
            DocumentoVehicularService documentoVehicularService) {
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

        return documentoVehicularService.listarPorVehiculo(vehiculoId)
                .stream()
                .map(DocumentoVehicularResponse::from)
                .toList();
    }

    @Operation(
            summary = "Registrar un documento para un vehículo",
            description = "Registra un documento con un archivo PDF, JPG o PNG de máximo 5 MB."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Documento creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403", description = "Usuario sin permisos."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe."),
            @ApiResponse(responseCode = "413", description = "Archivo demasiado grande."),
            @ApiResponse(responseCode = "422", description = "Fechas o archivo inválidos.")
    })
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public DocumentoVehicularResponse registrar(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long vehiculoId,
            @Valid @ModelAttribute DocumentoVehicularRequest request) {

        DocumentoVehicular documento =
                documentoVehicularService.registrar(vehiculoId, request);

        return DocumentoVehicularResponse.from(documento);
    }

    @Operation(
            summary = "Descargar documento vehicular",
            description = "Descarga el archivo asociado al documento de un vehículo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Archivo descargado."),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403", description = "Usuario sin permisos."),
            @ApiResponse(responseCode = "404", description = "Documento o archivo inexistente.")
    })
    @GetMapping("/{documentoId}/archivo")
    public ResponseEntity<Resource> descargar(
            @PathVariable Long vehiculoId,
            @PathVariable Long documentoId) {

        Path archivo = documentoVehicularService.descargar(
                vehiculoId, documentoId);

        String nombre = archivo.getFileName().toString();
        String extension = nombre.substring(nombre.lastIndexOf('.'));

        Resource recurso = new FileSystemResource(archivo);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename("documento-" + documentoId + extension)
                                .build()
                                .toString()
                )
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .body(recurso);
    }
}