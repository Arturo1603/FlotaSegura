package pe.flotasegura.documento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.config.DocumentosConfig;
import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.repository.DocumentoVehicularRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DocumentoVehicularServiceTest {

    @Mock
    private DocumentoVehicularRepository documentoVehicularRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @TempDir
    Path directorio;

    private DocumentoVehicularService documentoVehicularService;

    @BeforeEach
    void setUp() {
        documentoVehicularService = new DocumentoVehicularService(
                documentoVehicularRepository,
                vehiculoRepository,
                directorio.toString());
    }

    private Vehiculo vehiculo() {
        return new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    private MockMultipartFile pdf() {
        return new MockMultipartFile(
                "archivo", "soat.pdf", "application/pdf",
                new byte[]{37, 80, 68, 70, 45, 49});
    }

    private DocumentoVehicularRequest request(
            MockMultipartFile archivo) {

        return new DocumentoVehicularRequest(
                "SOAT", "12345678",
                LocalDate.of(2026, 1, 15),
                LocalDate.of(2027, 1, 15),
                archivo);
    }

    private void simularRegistro() {
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        when(documentoVehicularRepository.saveAndFlush(
                any(DocumentoVehicular.class)))
                .thenAnswer(i -> i.getArgument(0));
    }

    @Test
    void registrarGuardaElDocumentoDelVehiculo() throws Exception {
        Vehiculo vehiculo = vehiculo();

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(documentoVehicularRepository.saveAndFlush(
                any(DocumentoVehicular.class)))
                .thenAnswer(i -> i.getArgument(0));

        DocumentoVehicular resultado =
                documentoVehicularService.registrar(1L, request(pdf()));

        assertEquals("SOAT", resultado.getTipo());
        assertEquals("12345678", resultado.getNumero());
        assertEquals(vehiculo, resultado.getVehiculo());
        assertEquals(LocalDate.of(2027, 1, 15),
                resultado.getFechaVencimiento());

        String nombre = Path.of(resultado.getArchivoUrl())
                .getFileName().toString();

        assertTrue(Files.exists(directorio.resolve(nombre)));

        assertArrayEquals(
                pdf().getBytes(),
                Files.readAllBytes(directorio.resolve(nombre)));
    }

    @Test
    void registrarRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> documentoVehicularService.registrar(
                        99L, request(pdf())));

        verify(documentoVehicularRepository, never())
                .saveAndFlush(any(DocumentoVehicular.class));
    }

    @Test
    void listarPorVehiculoDevuelveLosDocumentos() {
        Vehiculo vehiculo = vehiculo();

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo));

        when(documentoVehicularRepository.findByVehiculoId(1L))
                .thenReturn(List.of(
                        new DocumentoVehicular(
                                vehiculo, "SOAT", "1", null, null, null),
                        new DocumentoVehicular(
                                vehiculo, "REVISION", "2", null, null, null)));

        assertEquals(2,
                documentoVehicularService.listarPorVehiculo(1L).size());
    }

    @Test
    void listarPorVehiculoRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(99L))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> documentoVehicularService.listarPorVehiculo(99L));
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-01-14", "2026-01-15"})
    void registrarRechazaFechaDeVencimientoInvalida(String fecha) {

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        DocumentoVehicularRequest request =
                new DocumentoVehicularRequest(
                        "SOAT", "123",
                        LocalDate.of(2026, 1, 15),
                        LocalDate.parse(fecha),
                        pdf());

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> documentoVehicularService.registrar(1L, request));

        assertEquals(
                "La fecha de vencimiento debe ser posterior a la fecha de emisión.",
                ex.getMessage());

        verify(documentoVehicularRepository, never()).saveAndFlush(any());
    }

    @Test
    void registrarAceptaDocumentoSinVencimiento() {
        simularRegistro();

        DocumentoVehicularRequest request =
                new DocumentoVehicularRequest(
                        "Tarjeta de Propiedad", "TP-123",
                        LocalDate.of(2026, 1, 15), null, pdf());

        assertNull(documentoVehicularService
                .registrar(1L, request).getFechaVencimiento());
    }

    @Test
    void registrarRechazaArchivoVacio() {
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "vacio.pdf", "application/pdf", new byte[0]);

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> documentoVehicularService.registrar(
                        1L, request(archivo)));

        assertEquals("Debes adjuntar un archivo.", ex.getMessage());
    }

    @Test
    void registrarRechazaArchivoAusente() {
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        assertThrows(ReglaNegocioException.class,
                () -> documentoVehicularService.registrar(
                        1L, request(null)));
    }

    @Test
    void registrarRechazaArchivoMayorA5MB() {
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "grande.pdf", "application/pdf",
                new byte[5 * 1024 * 1024 + 1]);

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> documentoVehicularService.registrar(
                        1L, request(archivo)));

        assertEquals("El archivo no puede superar los 5 MB.",
                ex.getMessage());
    }

    @Test
    void registrarAceptaArchivoDe5MB() {
        simularRegistro();

        byte[] contenido = new byte[5 * 1024 * 1024];
        byte[] cabecera = {37, 80, 68, 70, 45};

        System.arraycopy(cabecera, 0, contenido, 0, cabecera.length);

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "soat.pdf", "application/pdf", contenido);

        assertNotNull(documentoVehicularService
                .registrar(1L, request(archivo)).getArchivoUrl());
    }

    @ParameterizedTest
    @ValueSource(strings = {"archivo.exe", "archivo.txt", "archivo.pdf"})
    void registrarRechazaFormatoNoPermitido(String nombre) {
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", nombre, "application/octet-stream",
                new byte[]{1, 2, 3});

        ReglaNegocioException ex = assertThrows(
                ReglaNegocioException.class,
                () -> documentoVehicularService.registrar(
                        1L, request(archivo)));

        assertEquals(
                "Solo se permiten archivos PDF, JPG o PNG válidos.",
                ex.getMessage());
    }

    @Test
    void registrarAceptaImagenPng() {
        simularRegistro();

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "imagen.png", "image/png",
                new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10});

        assertTrue(documentoVehicularService
                .registrar(1L, request(archivo))
                .getArchivoUrl().endsWith(".png"));
    }

    @Test
    void registrarAceptaImagenJpeg() {
        simularRegistro();

        MockMultipartFile archivo = new MockMultipartFile(
                "archivo", "imagen.jpeg", "image/jpeg",
                new byte[]{(byte) 255, (byte) 216, (byte) 255});

        assertTrue(documentoVehicularService
                .registrar(1L, request(archivo))
                .getArchivoUrl().endsWith(".jpg"));
    }

    @Test
    void descargarRecuperaElArchivoRegistrado() throws Exception {
        simularRegistro();

        DocumentoVehicular documento =
                documentoVehicularService.registrar(1L, request(pdf()));

        when(documentoVehicularRepository.findByIdAndVehiculoId(7L, 1L))
                .thenReturn(Optional.of(documento));

        Path archivo = documentoVehicularService.descargar(1L, 7L);

        assertArrayEquals(
                pdf().getBytes(),
                Files.readAllBytes(archivo));
    }

    @Test
    void descargarRechazaDocumentoDeOtroVehiculo() {
        when(documentoVehicularRepository.findByIdAndVehiculoId(7L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> documentoVehicularService.descargar(2L, 7L));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "/documentos/seed.pdf",
            "/documentos/archivos/../../archivo.pdf",
            "/documentos/archivos/12345678-1234-1234-1234-123456789012.pdf"
    })
    void descargarRechazaArchivoNoDisponible(String referencia) {
        DocumentoVehicular documento = new DocumentoVehicular(
                vehiculo(), "SOAT", "123", null, null, referencia);

        when(documentoVehicularRepository.findByIdAndVehiculoId(7L, 1L))
                .thenReturn(Optional.of(documento));

        assertThrows(RecursoNoEncontradoException.class,
                () -> documentoVehicularService.descargar(1L, 7L));
    }

    @Test
    void registrarEliminaArchivoSiFallaLaBaseDeDatos() throws Exception {
        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        when(documentoVehicularRepository.saveAndFlush(any()))
                .thenThrow(new IllegalStateException("Error de base de datos"));

        assertThrows(IllegalStateException.class,
                () -> documentoVehicularService.registrar(
                        1L, request(pdf())));

        try (var archivos = Files.list(directorio)) {
            assertEquals(0, archivos.count());
        }
    }

    @Test
    void configuraLimiteDeCargaDe5MB() {
        var config = new DocumentosConfig().multipartConfigElement();

        assertEquals(5L * 1024 * 1024, config.getMaxFileSize());
        assertTrue(config.getMaxRequestSize() > config.getMaxFileSize());
    }

    @Test
    void registrarRechazaErrorDeAlmacenamiento() throws Exception {
        Path rutaInvalida = Files.createFile(
                directorio.resolve("archivo"));

        DocumentoVehicularService servicio =
                new DocumentoVehicularService(
                        documentoVehicularRepository,
                        vehiculoRepository,
                        rutaInvalida.toString());

        when(vehiculoRepository.findById(1L))
                .thenReturn(Optional.of(vehiculo()));

        assertThrows(java.io.UncheckedIOException.class,
                () -> servicio.registrar(1L, request(pdf())));

        verify(documentoVehicularRepository, never())
                .saveAndFlush(any());
    }
}