package pe.flotasegura.vehiculo.controller;

import pe.flotasegura.vehiculo.dto.AsignarRutaRequest;
import pe.flotasegura.vehiculo.dto.LecturaKilometrajeRequest;
import pe.flotasegura.vehiculo.dto.LecturaKilometrajeResponse;
import pe.flotasegura.vehiculo.dto.VehiculoRequest;
import pe.flotasegura.vehiculo.dto.VehiculoResponse;
import pe.flotasegura.vehiculo.model.LecturaKilometraje;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.service.VehiculoService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pe.flotasegura.vehiculo.dto.ConductorResponse;
import org.springframework.web.bind.annotation.RequestParam;
import pe.flotasegura.security.JwtService;
import org.springframework.security.core.Authentication;

import java.util.List;

@Tag(name = "Vehículos", description = "Operaciones sobre los vehículos de la flota.")
@RestController
@RequestMapping("/api/v1/vehiculos")
public class VehiculoController {

    private final VehiculoService vehiculoService;

    public VehiculoController(VehiculoService vehiculoService) {
        this.vehiculoService = vehiculoService;
    }

    @Operation(
            summary = "Registrar un vehículo",
            description = "Crea un vehículo. La placa no puede repetirse y el conductor, si se indica, debe existir."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Vehículo creado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El conductor indicado no existe."),
            @ApiResponse(responseCode = "422", description = "Ya existe un vehículo con esa placa.")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehiculoResponse registrar(@Valid @RequestBody VehiculoRequest request) {
        Vehiculo vehiculo = vehiculoService.registrar(request);
        return VehiculoResponse.from(vehiculo);
    }

    @Operation(
            summary = "Listar vehículos",
            description = "Devuelve los vehículos registrados y permite filtrar por tipo y estado."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de vehículos.")
    })
    @GetMapping
    public List<VehiculoResponse> listar(
            @RequestParam(name = "tipo", required = false) String tipo,
            @RequestParam(name = "estado", required = false) String estado) {

        return vehiculoService.listar(tipo, estado)
                .stream()
                .map(VehiculoResponse::from)
                .toList();
    }

    @Operation(
            summary = "Listar conductores",
            description = "Devuelve los conductores disponibles para asignar a un vehículo."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de conductores."),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403", description = "Usuario sin permisos.")
    })
    @GetMapping("/conductores")
    public List<ConductorResponse> listarConductores() {
        return vehiculoService.listarConductores()
                .stream()
                .map(ConductorResponse::from)
                .toList();
    }

    @Operation(
            summary = "Consultar un vehículo",
            description = "Devuelve un vehículo por su identificador."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vehículo encontrado."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe.")
    })
    @GetMapping("/{id}")
    public VehiculoResponse buscarPorId(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id) {
        return VehiculoResponse.from(vehiculoService.buscarPorId(id));
    }

    @Operation(
            summary = "Actualizar un vehículo",
            description = "Actualiza los datos generales de un vehículo sin modificar directamente su kilometraje ni su estado."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vehículo actualizado correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo o el conductor no existen."),
            @ApiResponse(responseCode = "422", description = "Ya existe un vehículo con esa placa.")
    })
    @PutMapping("/{id}")
    public VehiculoResponse actualizar(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody VehiculoRequest request) {
        Vehiculo vehiculo = vehiculoService.actualizar(id, request);
        return VehiculoResponse.from(vehiculo);
    }

    @Operation(
            summary = "Asignar vehículo a ruta",
            description = "Asigna un conductor al vehículo para operar en ruta; se rechaza si el vehículo está bloqueado por mantenimiento vencido."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Vehículo asignado a ruta correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "404", description = "El vehículo o el conductor no existen."),
            @ApiResponse(responseCode = "422", description = "Vehículo bloqueado por mantenimiento vencido o no disponible.")
    })
    @PatchMapping("/{id}/asignar-ruta")
    public VehiculoResponse asignarRuta(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody AsignarRutaRequest request) {
        return VehiculoResponse.from(vehiculoService.asignarRuta(id, request.conductorId()));
    }

    @Operation(
            summary = "Registrar salida de vehículo",
            description = "Autoriza la salida operativa del vehículo; se rechaza si está bloqueado por mantenimiento vencido."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Salida registrada correctamente."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe."),
            @ApiResponse(responseCode = "422", description = "Vehículo bloqueado por mantenimiento vencido o no disponible.")
    })
    @PostMapping("/{id}/salida")
    public VehiculoResponse registrarSalida(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id) {
        return VehiculoResponse.from(vehiculoService.registrarSalida(id));
    }

    @Operation(
            summary = "Eliminar un vehículo",
            description = "Elimina un vehículo existente."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Vehículo eliminado correctamente."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe.")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id) {
        vehiculoService.eliminar(id);
    }

    @Operation(
            summary = "Registrar lectura de kilometraje",
            description = "Registra el kilometraje sin permitir valores menores al actual y recalcula el mantenimiento."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Lectura registrada correctamente."),
            @ApiResponse(responseCode = "400", description = "Datos de entrada inválidos."),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403", description = "Usuario sin permisos o vehículo no asignado."),
            @ApiResponse(responseCode = "404", description = "El vehículo o usuario no existen."),
            @ApiResponse(responseCode = "422", description = "Kilometraje menor al registrado.")
    })
    @PostMapping("/{id}/kilometraje")
    @ResponseStatus(HttpStatus.CREATED)
    public LecturaKilometrajeResponse registrarKilometraje(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id,
            @Valid @RequestBody LecturaKilometrajeRequest request,
            Authentication autenticacion) {

        JwtService.JwtClaims claims =
                (JwtService.JwtClaims) autenticacion.getPrincipal();

        LecturaKilometraje lectura = vehiculoService.registrarKilometraje(
                id,
                claims.usuarioId(),
                claims.rol(),
                request
        );

        return LecturaKilometrajeResponse.from(lectura);
    }

    @Operation(
            summary = "Listar lecturas de kilometraje",
            description = "Devuelve el historial de kilometraje del vehículo, de la lectura más reciente a la más antigua."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de lecturas."),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403", description = "Usuario sin permisos o vehículo no asignado."),
            @ApiResponse(responseCode = "404", description = "El vehículo no existe.")
    })
    @GetMapping("/{id}/kilometraje")
    public List<LecturaKilometrajeResponse> listarKilometrajes(
            @Parameter(description = "Identificador del vehículo.", example = "1")
            @PathVariable Long id,
            Authentication autenticacion) {

        JwtService.JwtClaims claims =
                (JwtService.JwtClaims) autenticacion.getPrincipal();

        return vehiculoService.listarKilometrajes(
                        id,
                        claims.usuarioId(),
                        claims.rol())
                .stream()
                .map(LecturaKilometrajeResponse::from)
                .toList();
    }

    @Operation(
            summary = "Listar mis vehículos",
            description = "Devuelve los vehículos asignados al conductor autenticado."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de vehículos asignados."),
            @ApiResponse(responseCode = "401", description = "Usuario no autenticado."),
            @ApiResponse(responseCode = "403", description = "Usuario sin permisos.")
    })
    @GetMapping("/mis-vehiculos")
    public List<VehiculoResponse> listarMisVehiculos(
            Authentication autenticacion) {

        JwtService.JwtClaims claims =
                (JwtService.JwtClaims) autenticacion.getPrincipal();

        return vehiculoService.listarMisVehiculos(claims.usuarioId())
                .stream()
                .map(VehiculoResponse::from)
                .toList();
    }
}
