package pe.flotasegura.documento.service;

import pe.flotasegura.common.exception.RecursoNoEncontradoException;
import pe.flotasegura.documento.dto.DocumentoVehicularRequest;
import pe.flotasegura.documento.model.DocumentoVehicular;
import pe.flotasegura.documento.repository.DocumentoVehicularRepository;
import pe.flotasegura.vehiculo.model.Vehiculo;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentoVehicularServiceTest {

    @Mock
    private DocumentoVehicularRepository documentoVehicularRepository;

    @Mock
    private VehiculoRepository vehiculoRepository;

    @InjectMocks
    private DocumentoVehicularService documentoVehicularService;

    private Vehiculo vehiculo() {
        return new Vehiculo(null, "ABC-123", "Toyota", "Hilux", 2020,
                "CAMIONETA", 15000, "ACTIVO");
    }

    @Test
    void registrarGuardaElDocumentoDelVehiculo() {
        Vehiculo vehiculo = vehiculo();
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(documentoVehicularRepository.save(any(DocumentoVehicular.class)))
                .thenAnswer(i -> i.getArgument(0));
        DocumentoVehicularRequest request = new DocumentoVehicularRequest(
                "SOAT", "12345678", LocalDate.of(2024, 1, 15),
                LocalDate.of(2025, 1, 15), "https://x/soat.pdf");

        DocumentoVehicular resultado = documentoVehicularService.registrar(1L, request);

        assertEquals("SOAT", resultado.getTipo());
        assertEquals("12345678", resultado.getNumero());
        assertEquals(vehiculo, resultado.getVehiculo());
        assertEquals(LocalDate.of(2025, 1, 15), resultado.getFechaVencimiento());
    }

    @Test
    void registrarRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(99L)).thenReturn(Optional.empty());
        DocumentoVehicularRequest request = new DocumentoVehicularRequest(
                "SOAT", "1", null, null, null);

        assertThrows(RecursoNoEncontradoException.class,
                () -> documentoVehicularService.registrar(99L, request));

        verify(documentoVehicularRepository, never()).save(any(DocumentoVehicular.class));
    }

    @Test
    void listarPorVehiculoDevuelveLosDocumentos() {
        Vehiculo vehiculo = vehiculo();
        when(vehiculoRepository.findById(1L)).thenReturn(Optional.of(vehiculo));
        when(documentoVehicularRepository.findByVehiculoId(1L)).thenReturn(List.of(
                new DocumentoVehicular(vehiculo, "SOAT", "1", null, null, null),
                new DocumentoVehicular(vehiculo, "REVISION", "2", null, null, null)));

        List<DocumentoVehicular> documentos = documentoVehicularService.listarPorVehiculo(1L);

        assertEquals(2, documentos.size());
    }

    @Test
    void listarPorVehiculoRechazaVehiculoInexistente() {
        when(vehiculoRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(RecursoNoEncontradoException.class,
                () -> documentoVehicularService.listarPorVehiculo(99L));
    }
}
