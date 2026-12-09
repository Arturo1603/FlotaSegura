import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, TestRequest, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { Dashboard } from '../../core/models';
import { DashboardComponent } from './dashboard.component';

// Chart.js necesita un canvas real; en las pruebas se reemplaza por un doble.
const graficos = vi.hoisted(() => ({ creados: [] as { config: unknown; destroy: () => void }[] }));
vi.mock('chart.js/auto', () => ({
  default: class {
    destroy = vi.fn();
    constructor(_canvas: unknown, public config: unknown) {
      graficos.creados.push(this);
    }
  },
}));

// HU16: dashboard con indicadores, filtro por fechas y gráficos.
describe('DashboardComponent', () => {
  let fixture: ComponentFixture<DashboardComponent>;
  let component: DashboardComponent;
  let httpMock: HttpTestingController;

  const datos: Dashboard = {
    totalVehiculos: 6,
    ordenesAbiertas: 2,
    alertasPendientes: 3,
    fallasAbiertas: 1,
    repuestosBajoStock: 2,
    desde: '2026-12-01',
    hasta: '2026-12-08',
    disponibilidadFlota: 80,
    cumplimientoPreventivo: 75,
    costoMantenimiento: 1268.5,
    tiempoPromedioTallerDias: 1.5,
    ordenesPreventivas: 4,
    ordenesCorrectivas: 2,
    topCostoPorKm: [
      { placa: 'T3C-215', costoTotal: 980, kmRecorridos: 1200, costoPorKm: 0.82, ordenes: 2 },
      { placa: 'V1A-723', costoTotal: 288.5, kmRecorridos: 900, costoPorKm: 0.32, ordenes: 1 },
    ],
  };

  beforeEach(async () => {
    graficos.creados = [];
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [DashboardComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(DashboardComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock?.verify();
    TestBed.resetTestingModule();
  });

  function peticionDashboard(): TestRequest {
    return httpMock.expectOne((req) => req.url === '/api/v1/dashboard');
  }

  function responder(dashboard: Dashboard = datos): TestRequest {
    const req = peticionDashboard();
    req.flush(dashboard);
    httpMock.expectOne('/api/v1/ordenes').flush([]);
    fixture.detectChanges();
    return req;
  }

  it('sin fechas pide el dashboard sin parámetros (mes en curso)', () => {
    const req = responder();

    expect(req.request.params.keys()).toEqual([]);
    expect(component.cargando()).toBe(false);
  });

  it('muestra los indicadores de gestión del periodo', () => {
    responder();

    const valores = component.indicadores().map((kpi) => kpi.valor);
    expect(valores[0]).toBe('80 %');
    expect(valores[1]).toBe('75 %');
    expect(String(valores[2])).toContain('1');
    expect(valores[3]).toBe('1.5 días');
    expect(fixture.nativeElement.textContent).toContain('Periodo: 2026-12-01 al 2026-12-08');
  });

  it('muestra el top de vehículos por costo', () => {
    responder();

    const filas = fixture.nativeElement.querySelectorAll('tbody tr');
    expect(filas.length).toBe(2);
    expect(filas[0].textContent).toContain('T3C-215');
    expect(filas[0].textContent).toContain('1200');
    expect(filas[0].textContent).toContain('S/ 0.82');
  });

  it('indica cuando no hay órdenes cerradas en el periodo', () => {
    responder({ ...datos, topCostoPorKm: [] });

    expect(fixture.nativeElement.textContent).toContain('No hay vehículos con órdenes cerradas y kilometraje');
  });

  it('dibuja el gráfico de preventivas contra correctivas', () => {
    responder();

    const dona = [...graficos.creados].reverse().find(
      (g) => (g.config as { type: string }).type === 'doughnut',
    ) as { config: { data: { datasets: { data: number[] }[] } } } | undefined;
    expect(dona?.config.data.datasets[0].data).toEqual([4, 2]);
  });

  it('muestra "Sin datos" cuando no hay disponibilidad ni cumplimiento', () => {
    responder({ ...datos, disponibilidadFlota: null, cumplimientoPreventivo: null });

    const valores = component.indicadores().map((kpi) => kpi.valor);
    expect(valores[0]).toBe('Sin datos');
    expect(valores[1]).toBe('Sin datos');
  });

  it('marca como estado actual los indicadores que no dependen del periodo', () => {
    responder();

    const notas = component.kpis().filter((kpi) => kpi.nota).map((kpi) => kpi.etiqueta);
    expect(notas).toEqual(['Vehículos registrados', 'Repuestos bajo stock']);
    expect(fixture.nativeElement.textContent).toContain('Estado actual');
  });

  it('aplica el filtro de fechas', () => {
    responder();

    component.cambiarDesde({ target: { value: '2026-11-01' } } as unknown as Event);
    component.cambiarHasta({ target: { value: '2026-11-30' } } as unknown as Event);
    component.aplicarFiltro();

    const req = peticionDashboard();
    expect(req.request.params.get('desde')).toBe('2026-11-01');
    expect(req.request.params.get('hasta')).toBe('2026-11-30');
    req.flush(datos);
    httpMock.expectOne('/api/v1/ordenes').flush([]);
  });

  it('no consulta si la fecha inicial es posterior a la final', () => {
    responder();

    component.desde.set('2026-12-08');
    component.hasta.set('2026-12-01');
    component.aplicarFiltro();

    httpMock.expectNone((req) => req.url === '/api/v1/dashboard');
    expect(component.error()).toBe('La fecha inicial no puede ser posterior a la fecha final.');
  });

  it('limpiar el filtro vuelve al mes en curso', () => {
    responder();
    component.desde.set('2026-11-01');
    component.hasta.set('2026-11-30');

    component.limpiarFiltro();

    expect(component.desde()).toBe('');
    expect(peticionDashboard().request.params.keys()).toEqual([]);
    httpMock.expectOne('/api/v1/ordenes').flush([]);
  });

  it('muestra el mensaje del backend ante un 422', () => {
    httpMock.expectOne('/api/v1/ordenes').flush([]);
    peticionDashboard().flush(
      { mensaje: 'La fecha inicial no puede ser posterior a la fecha final.' },
      { status: 422, statusText: 'Unprocessable' },
    );

    expect(component.error()).toBe('La fecha inicial no puede ser posterior a la fecha final.');
    expect(component.cargando()).toBe(false);
  });

  it('indica que no hay conexión y permite reintentar', () => {
    httpMock.expectOne('/api/v1/ordenes').flush([]);
    peticionDashboard().error(new ProgressEvent('error'));
    fixture.detectChanges();

    expect(component.error()).toContain('No se pudo conectar');
    const reintentar = fixture.nativeElement.querySelector('.reintentar') as HTMLButtonElement;
    reintentar.click();
    responder();
    expect(component.error()).toBeNull();
  });

  it('muestra un error genérico si el backend falla', () => {
    httpMock.expectOne('/api/v1/ordenes').flush([]);
    peticionDashboard().flush(null, { status: 500, statusText: 'Error' });

    expect(component.error()).toBe('No se pudieron cargar los indicadores del dashboard.');
  });

  it('cuenta las órdenes por estado, incluidos estados adicionales', () => {
    peticionDashboard().flush(datos);
    httpMock.expectOne('/api/v1/ordenes').flush([
      { id: 1, estado: 'ABIERTA', fechaApertura: '2026-12-02T09:00:00' },
      { id: 2, estado: 'CERRADA', fechaApertura: '2026-12-03T09:00:00' },
      { id: 3, estado: 'CANCELADA', fechaApertura: '2026-12-08T09:00:00' },
      // fuera del periodo: no se cuenta
      { id: 4, estado: 'ABIERTA', fechaApertura: '2026-11-20T09:00:00' },
      { id: 5, estado: 'ABIERTA', fechaApertura: null },
    ]);
    fixture.detectChanges();

    const barras = [...graficos.creados].reverse().find(
      (g) => (g.config as { type: string }).type === 'bar',
    ) as { config: { data: { labels: string[]; datasets: { data: number[] }[] } } } | undefined;
    expect(barras?.config.data.labels).toContain('Cancelada');
    expect(barras?.config.data.datasets[0].data).toEqual([1, 0, 1, 1]);
  });

  it('destruye los gráficos al salir', () => {
    responder();

    fixture.destroy();

    expect(graficos.creados.every((g) => (g.destroy as ReturnType<typeof vi.fn>).mock.calls.length > 0)).toBe(true);
  });
});
