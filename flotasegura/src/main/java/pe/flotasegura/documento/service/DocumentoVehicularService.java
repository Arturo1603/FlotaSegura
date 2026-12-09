package pe.flotasegura.documento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.repository.DocumentoVehicularRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class DocumentoVehicularService {

    public static final long TAMANO_MAXIMO = 5L * 1024 * 1024;

    private static final String PREFIJO_ARCHIVO = "/documentos/archivos/";

    private final DocumentoVehicularRepository documentoVehicularRepository;
    private final VehiculoRepository vehiculoRepository;
    private final Path directorio;

    public DocumentoVehicularService(
            DocumentoVehicularRepository documentoVehicularRepository,
            VehiculoRepository vehiculoRepository,
            @Value("${flotasegura.documentos.directorio:${user.home}/.flotasegura/documentos}")
            String directorio) {

        this.documentoVehicularRepository = documentoVehicularRepository;
        this.vehiculoRepository = vehiculoRepository;
        this.directorio = Path.of(directorio).toAbsolutePath().normalize();
    }

    @Transactional(readOnly = true)
    public List<DocumentoVehicular> listarPorVehiculo(Long vehiculoId) {
        buscarVehiculo(vehiculoId);
        return documentoVehicularRepository.findByVehiculoId(vehiculoId);
    }

    @Transactional
    public DocumentoVehicular registrar(
            Long vehiculoId, DocumentoVehicularRequest request) {

        Vehiculo vehiculo = buscarVehiculo(vehiculoId);

        if (request.fechaVencimiento() != null
                && !request.fechaVencimiento().isAfter(request.fechaEmision())) {

            throw new ReglaNegocioException(
                    "La fecha de vencimiento debe ser posterior a la fecha de emisión.");
        }

        String nombre = guardarArchivo(request.archivo());

        DocumentoVehicular documento = new DocumentoVehicular(
                vehiculo,
                request.tipo(),
                request.numero(),
                request.fechaEmision(),
                request.fechaVencimiento(),
                PREFIJO_ARCHIVO + nombre
        );

        try {
            return documentoVehicularRepository.saveAndFlush(documento);
        } catch (RuntimeException ex) {
            try {
                Files.deleteIfExists(directorio.resolve(nombre));
            } catch (IOException errorArchivo) {
                ex.addSuppressed(errorArchivo);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public Path descargar(Long vehiculoId, Long documentoId) {
        DocumentoVehicular documento = documentoVehicularRepository
                .findByIdAndVehiculoId(documentoId, vehiculoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe el documento indicado para este vehículo."));

        String referencia = documento.getArchivoUrl();

        if (referencia == null || !referencia.startsWith(PREFIJO_ARCHIVO)) {
            throw new RecursoNoEncontradoException(
                    "El documento no tiene un archivo disponible.");
        }

        String nombre = referencia.substring(PREFIJO_ARCHIVO.length());

        if (!nombre.matches("[0-9a-f-]{36}\\.(pdf|jpg|png)")) {
            throw new RecursoNoEncontradoException(
                    "El documento no tiene un archivo disponible.");
        }

        Path archivo = directorio.resolve(nombre);

        if (!Files.isRegularFile(archivo, LinkOption.NOFOLLOW_LINKS)) {
            throw new RecursoNoEncontradoException(
                    "El archivo del documento no está disponible.");
        }

        return archivo;
    }

    private String guardarArchivo(MultipartFile archivo) {
        if (archivo == null || archivo.isEmpty()) {
            throw new ReglaNegocioException(
                    "Debes adjuntar un archivo.");
        }

        if (archivo.getSize() > TAMANO_MAXIMO) {
            throw new ReglaNegocioException(
                    "El archivo no puede superar los 5 MB.");
        }

        try {
            byte[] contenido = archivo.getBytes();
            String extension = validarFormato(archivo, contenido);

            String nombre = UUID.randomUUID() + extension;

            Files.createDirectories(directorio);

            Files.write(
                    directorio.resolve(nombre),
                    contenido,
                    StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE
            );

            return nombre;

        } catch (IOException ex) {
            throw new UncheckedIOException(
                    "No se pudo almacenar el documento.", ex);
        }
    }

    private String validarFormato(
            MultipartFile archivo, byte[] contenido) {

        String nombre = archivo.getOriginalFilename();

        nombre = nombre == null
                ? ""
                : nombre.toLowerCase(Locale.ROOT);

        if (nombre.endsWith(".pdf")
                && comienzaCon(contenido,
                new byte[]{37, 80, 68, 70, 45})) {
            return ".pdf";
        }

        if (nombre.endsWith(".png")
                && comienzaCon(contenido,
                new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10})) {
            return ".png";
        }

        if ((nombre.endsWith(".jpg") || nombre.endsWith(".jpeg"))
                && comienzaCon(contenido,
                new byte[]{(byte) 255, (byte) 216, (byte) 255})) {
            return ".jpg";
        }

        throw new ReglaNegocioException(
                "Solo se permiten archivos PDF, JPG o PNG válidos.");
    }

    private boolean comienzaCon(byte[] contenido, byte[] prefijo) {
        return contenido.length >= prefijo.length
                && Arrays.equals(
                contenido, 0, prefijo.length,
                prefijo, 0, prefijo.length);
    }

    private Vehiculo buscarVehiculo(Long vehiculoId) {
        return vehiculoRepository.findById(vehiculoId)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "No existe un vehículo con el ID " + vehiculoId + "."));
    }
}