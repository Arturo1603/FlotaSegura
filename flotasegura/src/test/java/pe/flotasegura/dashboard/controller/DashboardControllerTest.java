package pe.flotasegura.dashboard.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import pe.flotasegura.common.exception.GlobalExceptionHandler;
import pe.flotasegura.common.exception.ReglaNegocioException;
import pe.flotasegura.dashboard.dto.DashboardResponse;
import pe.flotasegura.dashboard.service.DashboardService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    @InjectMocks
    private DashboardController dashboardController;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(dashboardController)
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private DashboardResponse respuesta() {
        return new DashboardResponse(12, 3, 4, 2, 1,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 8),
                80.0, 75.0, new BigDecimal("1268.50"), 1.5, 4, 2,
                List.of(new DashboardResponse.CostoPorKmVehiculo("T3C-215", new BigDecimal("980.00"), 1200,
                        new BigDecimal("0.82"), 2)));
    }

    @Test
    void obtenerDevuelve200ConLosIndicadores() throws Exception {
        when(dashboardService.obtener(null, null)).thenReturn(respuesta());

        mockMvc.perform(get("/api/v1/dashboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalVehiculos").value(12))
                .andExpect(jsonPath("$.ordenesAbiertas").value(3))
                .andExpect(jsonPath("$.alertasPendientes").value(4))
                .andExpect(jsonPath("$.fallasAbiertas").value(2))
                .andExpect(jsonPath("$.repuestosBajoStock").value(1))
                .andExpect(jsonPath("$.disponibilidadFlota").value(80.0))
                .andExpect(jsonPath("$.cumplimientoPreventivo").value(75.0))
                .andExpect(jsonPath("$.costoMantenimiento").value(1268.50))
                .andExpect(jsonPath("$.topCostoPorKm[0].placa").value("T3C-215"))
                .andExpect(jsonPath("$.topCostoPorKm[0].costoPorKm").value(0.82));
    }

    @Test
    void obtenerAceptaElPeriodo() throws Exception {
        LocalDate desde = LocalDate.of(2026, 11, 1);
        LocalDate hasta = LocalDate.of(2026, 11, 30);
        when(dashboardService.obtener(desde, hasta)).thenReturn(respuesta());

        mockMvc.perform(get("/api/v1/dashboard").param("desde", "2026-11-01").param("hasta", "2026-11-30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ordenesPreventivas").value(4));
    }

    @Test
    void obtenerDevuelve422ConPeriodoInvertido() throws Exception {
        LocalDate desde = LocalDate.of(2026, 12, 8);
        LocalDate hasta = LocalDate.of(2026, 12, 1);
        when(dashboardService.obtener(desde, hasta))
                .thenThrow(new ReglaNegocioException("La fecha inicial no puede ser posterior a la fecha final."));

        mockMvc.perform(get("/api/v1/dashboard").param("desde", "2026-12-08").param("hasta", "2026-12-01"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensaje").value("La fecha inicial no puede ser posterior a la fecha final."));
    }
}
