package pe.flotasegura.dashboard.controller;

import pe.flotasegura.alerta.repository.AlertaRepository;
import pe.flotasegura.falla.repository.ReporteFallaRepository;
import pe.flotasegura.orden.repository.OrdenTrabajoRepository;
import pe.flotasegura.repuesto.repository.RepuestoRepository;
import pe.flotasegura.vehiculo.repository.VehiculoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private VehiculoRepository vehiculoRepository;

    @Mock
    private OrdenTrabajoRepository ordenTrabajoRepository;

    @Mock
    private AlertaRepository alertaRepository;

    @Mock
    private ReporteFallaRepository reporteFallaRepository;

    @Mock
    private RepuestoRepository repuestoRepository;

    @InjectMocks
    private DashboardController dashboardController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(dashboardController).build();
    }

    @Test
    void obtenerDevuelve200ConLosConteos() throws Exception {
        when(vehiculoRepository.count()).thenReturn(12L);
        when(ordenTrabajoRepository.countByEstado("ABIERTA")).thenReturn(3L);
        when(alertaRepository.countByAtendidaFalse()).thenReturn(4L);
        when(reporteFallaRepository.countByEstado("ABIERTO")).thenReturn(2L);
        when(repuestoRepository.countBajoStock()).thenReturn(1L);

        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehiculos").value(12))
                .andExpect(jsonPath("$.ordenesAbiertas").value(3))
                .andExpect(jsonPath("$.alertasPendientes").value(4))
                .andExpect(jsonPath("$.fallasAbiertas").value(2))
                .andExpect(jsonPath("$.repuestosBajoStock").value(1));
    }
}
