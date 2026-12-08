import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { PlanMantenimiento, ProgramacionMantenimiento, Vehiculo } from '../../core/models';
import { ProgramacionListComponent } from './programacion-list.component';

describe('ProgramacionListComponent', () => {
  let fixture: ComponentFixture<ProgramacionListComponent>;
  let component: ProgramacionListComponent;
  let httpMock: HttpTestingController;

  const vehiculosMock: Vehiculo[] = [
    {
      id: 1,
      placa: 'V1A-723',
      marca: 'Toyota',
      modelo: 'Hilux',
      anio: 2022,
      tipo: 'CAMIONETA',
      kmActual: 15000,
      estado: 'ACTIVO',
      conductorId: null,
      conductorNombre: null,
    },
  ];

  const planesMock: PlanMantenimiento[] = [
    {
      id: 1,
      nombre: 'Cambio de aceite',
      tipoVehiculo: 'CAMIONETA',
      intervaloKm: 5000,
      intervaloDias: 180,
      toleranciaKm: 500,
      activo: true,
    },
  ];

  const programacionesMock: ProgramacionMantenimiento[] = [
    {
      id: 1,
      vehiculoId: 1,
      vehiculoPlaca: 'V1A-723',
      planId: 1,
      planNombre: 'Cambio de aceite',
      ultimoKm: 10000,
      ultimaFecha: '2026-01-01',
      proximoKm: 20000,
      proximaFecha: '2026-07-01',
      estado: 'PENDIENTE',
    },
    {
      id: 2,
      vehiculoId: 1,
      vehiculoPlaca: 'C2B-489',
      planId: 1,
      planNombre: 'Revisión de frenos',
      ultimoKm: 10000,
      ultimaFecha: '2026-01-01',
      proximoKm: 15500,
      proximaFecha: '2026-06-15',
      estado: 'PROXIMO',
    },
    {
      id: 3,
      vehiculoId: 1,
      vehiculoPlaca: 'T3C-215',
      planId: 1,
      planNombre: 'Mantenimiento mayor',
      ultimoKm: 10000,
      ultimaFecha: '2025-01-01',
      proximoKm: 14000,
      proximaFecha: '2026-01-01',
      estado: 'VENCIDO',
    },
  ];

  function responderCatalogos(): void {
    httpMock.expectOne('/api/v1/vehiculos').flush(vehiculosMock);
    httpMock.expectOne('/api/v1/planes').flush(planesMock);
  }

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ProgramacionListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(ProgramacionListComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('muestra estado cargando inicialmente', () => {
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Cargando programaciones…');

    httpMock.expectOne('/api/v1/programaciones').flush([]);
    responderCatalogos();
  });

  it('muestra estado vacío cuando no hay programaciones', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/programaciones').flush([]);
    responderCatalogos();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No hay programaciones registradas.');
  });

  it('muestra semáforo de estados PENDIENTE, PROXIMO y VENCIDO', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/programaciones').flush(programacionesMock);
    responderCatalogos();
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('V1A-723');
    expect(texto).toContain('Al día');
    expect(texto).toContain('Próximo');
    expect(texto).toContain('Vencido');
    expect(fixture.nativeElement.querySelector('.badge-green')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.badge-amber')).toBeTruthy();
    expect(fixture.nativeElement.querySelector('.badge-red')).toBeTruthy();
  });

  it('muestra err.error.mensaje cuando falla la carga', () => {
    const consoleSpy = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    fixture.detectChanges();
    httpMock
      .expectOne('/api/v1/programaciones')
      .flush({ mensaje: 'Error al consultar programaciones.' }, { status: 500, statusText: 'Server Error' });
    responderCatalogos();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Error al consultar programaciones.');
    consoleSpy.mockRestore();
  });

  it('no envía petición si el formulario es inválido', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/programaciones').flush([]);
    responderCatalogos();
    fixture.detectChanges();

    component.alternarFormulario();
    component.crear();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('El vehículo es obligatorio');
    expect(fixture.nativeElement.textContent).toContain('El plan es obligatorio');
    httpMock.expectNone('/api/v1/programaciones');
  });

  it('envía POST /api/v1/programaciones y recarga la lista', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/programaciones').flush([]);
    responderCatalogos();
    fixture.detectChanges();

    component.alternarFormulario();
    component.formulario.patchValue({
      vehiculoId: 1,
      planId: 1,
      ultimoKm: 10000,
      ultimaFecha: '2026-01-01',
    });

    component.crear();

    const postReq = httpMock.expectOne('/api/v1/programaciones');
    expect(postReq.request.method).toBe('POST');
    expect(postReq.request.body).toEqual({
      vehiculoId: 1,
      planId: 1,
      ultimoKm: 10000,
      ultimaFecha: '2026-01-01',
      proximoKm: null,
      proximaFecha: null,
      estado: 'PENDIENTE',
    });
    postReq.flush(programacionesMock[0]);

    httpMock.expectOne('/api/v1/programaciones').flush([programacionesMock[0]]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Programación creada correctamente.');
  });

  it('muestra indicador de vehículo bloqueado cuando el vehículo está en estado BLOQUEADO', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/programaciones').flush([programacionesMock[0]]);
    httpMock.expectOne('/api/v1/vehiculos').flush([{ ...vehiculosMock[0], estado: 'BLOQUEADO' }]);
    httpMock.expectOne('/api/v1/planes').flush(planesMock);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Vehículo bloqueado');
  });
});
