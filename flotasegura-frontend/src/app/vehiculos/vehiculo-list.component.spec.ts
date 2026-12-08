import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { Alerta, Vehiculo } from '../core/models';
import { VehiculoListComponent } from './vehiculo-list.component';

describe('VehiculoListComponent', () => {
  let fixture: ComponentFixture<VehiculoListComponent>;
  let component: VehiculoListComponent;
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
      conductorId: 5,
      conductorNombre: 'Carlos',
    },
    {
      id: 2,
      placa: 'T3C-215',
      marca: 'Volvo',
      modelo: 'FH',
      anio: 2020,
      tipo: 'CAMION',
      kmActual: 162000,
      estado: 'BLOQUEADO',
      conductorId: null,
      conductorNombre: null,
    },
    {
      id: 3,
      placa: 'C2B-489',
      marca: 'Hyundai',
      modelo: 'H100',
      anio: 2021,
      tipo: 'CAMIONETA',
      kmActual: 120000,
      estado: 'EN_TALLER',
      conductorId: null,
      conductorNombre: null,
    },
  ];

  const alertasMock: Alerta[] = [
    {
      id: 10,
      vehiculoId: 2,
      vehiculoPlaca: 'T3C-215',
      tipo: 'VEHICULO_BLOQUEADO',
      nivel: 'ALTA',
      mensaje: 'Vehículo T3C-215 bloqueado por superar tolerancia de mantenimiento.',
      fechaGeneracion: '2026-06-01T10:00:00',
      atendida: false,
    },
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [VehiculoListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(VehiculoListComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('muestra skeleton cargando antes de responder', () => {
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('.skeleton-table')).toBeTruthy();

    httpMock.expectOne('/api/v1/vehiculos').flush([]);
    httpMock.expectOne('/api/v1/alertas?atendida=false').flush([]);
  });

  it('muestra estado vacío cuando no hay vehículos', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/vehiculos').flush([]);
    httpMock.expectOne('/api/v1/alertas?atendida=false').flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No hay vehículos registrados.');
  });

  it('muestra vehículos con estado BLOQUEADO, motivo de alerta y botón de salida deshabilitado', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/vehiculos').flush(vehiculosMock);
    httpMock.expectOne('/api/v1/alertas?atendida=false').flush(alertasMock);
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Hay 1 vehículo(s) bloqueado(s) por mantenimiento vencido');
    expect(texto).toContain('V1A-723');
    expect(texto).toContain('Activo');
    expect(texto).toContain('T3C-215');
    expect(texto).toContain('Bloqueado');
    expect(texto).toContain('Vehículo T3C-215 bloqueado por superar tolerancia de mantenimiento.');
    expect(texto).toContain('En taller');

    const botones = Array.from(
      fixture.nativeElement.querySelectorAll('tbody button') as NodeListOf<HTMLButtonElement>,
    );
    expect(botones[0].disabled).toBe(false);
    expect(botones[1].disabled).toBe(true);
    expect(botones[2].disabled).toBe(true);
  });

  it('muestra el mensaje de error del backend si falla la carga', () => {
    const consoleSpy = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    fixture.detectChanges();

    httpMock
      .expectOne('/api/v1/vehiculos')
      .flush({ mensaje: 'Error al consultar vehículos.' }, { status: 500, statusText: 'Server Error' });
    httpMock.expectOne('/api/v1/alertas?atendida=false').flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Error al consultar vehículos.');
    consoleSpy.mockRestore();
  });

  it('registra salida para un vehículo ACTIVO y muestra error 422 si backend rechaza', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/vehiculos').flush([vehiculosMock[0]]);
    httpMock.expectOne('/api/v1/alertas?atendida=false').flush([]);
    fixture.detectChanges();

    component.registrarSalida(vehiculosMock[0]);
    const postReq = httpMock.expectOne('/api/v1/vehiculos/1/salida');
    expect(postReq.request.method).toBe('POST');
    postReq.flush(vehiculosMock[0]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Salida registrada para el vehículo V1A-723.');

    component.registrarSalida(vehiculosMock[0]);
    httpMock.expectOne('/api/v1/vehiculos/1/salida').flush(
      { mensaje: 'El vehículo V1A-723 está bloqueado por mantenimiento vencido.' },
      { status: 422, statusText: 'Unprocessable Entity' },
    );
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain(
      'El vehículo V1A-723 está bloqueado por mantenimiento vencido.',
    );
  });
});
