import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { MovimientoInventario, Repuesto } from '../core/models';
import { KardexRepuestoComponent } from './kardex-repuesto.component';

describe('KardexRepuestoComponent', () => {
  let fixture: ComponentFixture<KardexRepuestoComponent>;
  let component: KardexRepuestoComponent;
  let httpMock: HttpTestingController;

  const repuestoMock: Repuesto = {
    id: 1,
    codigo: 'REP-001',
    nombre: 'Filtro de aceite',
    unidadMedida: 'UND',
    stockActual: 4,
    stockMinimo: 5,
    costoUnitario: 35,
    stockBajo: true,
  };

  const movimientoMock: MovimientoInventario = {
    id: 1,
    repuestoId: 1,
    repuestoNombre: 'Filtro de aceite',
    usuarioId: 2,
    usuarioNombre: 'Miguel',
    tipo: 'SALIDA',
    cantidad: 6,
    motivo: 'Consumo',
    fecha: '2026-12-09T10:00:00',
    saldo: 4,
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [KardexRepuestoComponent],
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

    fixture = TestBed.createComponent(KardexRepuestoComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
  });

  function cargarDatos(
    movimientos: MovimientoInventario[],
    repuesto: Repuesto = repuestoMock,
  ): void {
    httpMock.expectOne('/api/v1/repuestos/1').flush(repuesto);

    httpMock.expectOne('/api/v1/repuestos/1/movimientos').flush(movimientos);

    fixture.detectChanges();
  }

  it('muestra los movimientos y el saldo del kardex', () => {
    cargarDatos([movimientoMock]);

    expect(component.movimientos()).toEqual([movimientoMock]);

    expect(fixture.nativeElement.textContent).toContain('SALIDA');

    expect(fixture.nativeElement.textContent).toContain('Miguel');

    expect(fixture.nativeElement.textContent).toContain('Alerta: Stock bajo');
  });

  it('muestra stock suficiente después de una reposición', () => {
    cargarDatos([], {
      ...repuestoMock,
      stockActual: 10,
      stockBajo: false,
    });

    expect(fixture.nativeElement.textContent).toContain('Stock suficiente');

    expect(fixture.nativeElement.textContent).not.toContain('Alerta: Stock bajo');
  });

  it('muestra un mensaje cuando no hay movimientos', () => {
    cargarDatos([]);

    expect(fixture.nativeElement.textContent).toContain('No hay movimientos registrados');
  });

  it('permite registrar otro movimiento', () => {
    cargarDatos([movimientoMock]);

    const router = TestBed.inject(Router);

    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    component.abrirMovimientos();

    expect(navegar).toHaveBeenCalledWith(['/repuestos', 1, 'movimientos']);
  });

  it('muestra un error cuando no puede cargar el kardex', () => {
    httpMock.expectOne('/api/v1/repuestos/1').flush(repuestoMock);

    httpMock
      .expectOne('/api/v1/repuestos/1/movimientos')
      .flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.error()).toBe('No se pudo cargar el kardex.');
  });
});
