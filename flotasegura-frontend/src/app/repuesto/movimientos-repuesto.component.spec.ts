import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { Repuesto } from '../core/models';
import { MovimientosRepuestoComponent } from './movimientos-repuesto.component';

describe('MovimientosRepuestoComponent', () => {
  let fixture: ComponentFixture<MovimientosRepuestoComponent>;
  let component: MovimientosRepuestoComponent;
  let httpMock: HttpTestingController;
  let router: Router;

  const repuestoMock: Repuesto = {
    id: 1,
    codigo: 'REP-001',
    nombre: 'Filtro de aceite',
    unidadMedida: 'UND',
    stockActual: 20,
    stockMinimo: 5,
    costoUnitario: 35,
    stockBajo: false,
  };

  const ruta = '/api/v1/repuestos/1/movimientos';

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MovimientosRepuestoComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        provideRouter([]),
        {
          provide: ActivatedRoute,
          useValue: {
            snapshot: {
              paramMap: convertToParamMap({ id: '1' }),
            },
          },
        },
      ],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);

    fixture = TestBed.createComponent(MovimientosRepuestoComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
  });

  function cargarRepuesto(): void {
    httpMock.expectOne('/api/v1/repuestos/1').flush(repuestoMock);

    fixture.detectChanges();
  }

  it('muestra el stock disponible', () => {
    cargarRepuesto();

    expect(component.stockActual()).toBe(20);

    expect(fixture.nativeElement.textContent).toContain('Stock disponible: 20');
  });

  it('registra una entrada y redirige al kardex', () => {
    cargarRepuesto();

    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    component.form.setValue({
      tipo: 'ENTRADA',
      cantidad: 5,
      motivo: 'Compra',
    });

    component.onSubmit();

    const peticion = httpMock.expectOne(ruta);

    expect(peticion.request.method).toBe('POST');

    expect(peticion.request.body).toEqual({
      tipo: 'ENTRADA',
      cantidad: 5,
      motivo: 'Compra',
    });

    peticion.flush({
      tipo: 'ENTRADA',
      cantidad: 5,
      saldo: 25,
    });

    expect(navegar).toHaveBeenCalledWith(['/repuestos', 1, 'kardex']);

    expect(component.guardando()).toBe(false);
  });

  it('muestra el error de stock insuficiente', () => {
    cargarRepuesto();

    component.form.setValue({
      tipo: 'SALIDA',
      cantidad: 100,
      motivo: 'Consumo',
    });

    component.onSubmit();

    httpMock.expectOne(ruta).flush(
      {
        mensaje: 'El stock actual es insuficiente para realizar la salida.',
      },
      {
        status: 422,
        statusText: 'Unprocessable Entity',
      },
    );

    expect(component.error()).toBe('El stock actual es insuficiente para realizar la salida.');

    expect(component.guardando()).toBe(false);
    expect(component.stockActual()).toBe(20);
  });

  it('rechaza una cantidad negativa', () => {
    cargarRepuesto();

    component.form.setValue({
      tipo: 'SALIDA',
      cantidad: -5,
      motivo: 'Consumo',
    });

    component.onSubmit();

    expect(component.form.invalid).toBe(true);

    httpMock.expectNone(ruta);
  });

  it('muestra un error cuando no puede cargar el repuesto', () => {
    httpMock.expectOne('/api/v1/repuestos/1').flush(
      {},
      {
        status: 404,
        statusText: 'Not Found',
      },
    );

    expect(component.error()).toBe('No se pudo cargar el repuesto.');
  });
});
