import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { Repuesto } from '../core/models';
import { RepListComponent } from './repuesto-list.component';

describe('RepListComponent', () => {
  let fixture: ComponentFixture<RepListComponent>;
  let component: RepListComponent;
  let httpMock: HttpTestingController;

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

  const repuestoBajoStock: Repuesto = {
    ...repuestoMock,
    id: 2,
    codigo: 'REP-002',
    nombre: 'Filtro de aire',
    stockActual: 3,
    stockBajo: true,
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [RepListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);

    fixture = TestBed.createComponent(RepListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('muestra el estado de carga', () => {
    expect(fixture.nativeElement.textContent).toContain('Cargando repuestos...');

    httpMock.expectOne('/api/v1/repuestos').flush([]);
  });

  it('muestra los repuestos y calcula los indicadores', () => {
    httpMock.expectOne('/api/v1/repuestos').flush([repuestoMock, repuestoBajoStock]);

    fixture.detectChanges();

    expect(component.repuestos().length).toBe(2);
    expect(component.bajoStock()).toBe(1);
    expect(component.stockSuficiente()).toBe(1);

    expect(fixture.nativeElement.textContent).toContain(
      'Hay 1 repuesto(s) por debajo del stock mínimo.',
    );

    expect(fixture.nativeElement.querySelectorAll('.badge-red').length).toBe(1);
  });

  it('no muestra alertas si el stock es suficiente', () => {
    httpMock.expectOne('/api/v1/repuestos').flush([repuestoMock]);

    fixture.detectChanges();

    expect(component.bajoStock()).toBe(0);

    expect(fixture.nativeElement.querySelector('.aviso-stock')).toBeNull();
  });

  it('muestra un mensaje si no hay repuestos', () => {
    httpMock.expectOne('/api/v1/repuestos').flush([]);

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No hay repuestos registrados.');
  });

  it('muestra un error si falla la consulta', () => {
    httpMock.expectOne('/api/v1/repuestos').flush({}, { status: 500, statusText: 'Server Error' });

    fixture.detectChanges();

    expect(component.error()).toBe('No se pudieron cargar los repuestos.');
  });
});
