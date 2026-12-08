import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { vi } from 'vitest';
import { PlanMantenimiento } from '../../core/models';
import { PlanListComponent } from './plan-list.component';

describe('PlanListComponent', () => {
  let fixture: ComponentFixture<PlanListComponent>;
  let component: PlanListComponent;
  let httpMock: HttpTestingController;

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
    {
      id: 2,
      nombre: 'Revisión anual',
      tipoVehiculo: null,
      intervaloKm: null,
      intervaloDias: 365,
      toleranciaKm: 0,
      activo: false,
    },
  ];

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [PlanListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(PlanListComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('muestra estado cargando antes de recibir respuesta', () => {
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toContain('Cargando planes…');

    const req = httpMock.expectOne('/api/v1/planes');
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('muestra estado vacío cuando no hay planes', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No hay planes registrados.');
  });

  it('muestra la tabla con datos cuando existen planes', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush(planesMock);
    fixture.detectChanges();

    const texto = fixture.nativeElement.textContent as string;
    expect(texto).toContain('Cambio de aceite');
    expect(texto).toContain('CAMIONETA');
    expect(texto).toContain('5 000 km');
    expect(texto).toContain('180 días');
    expect(texto).toContain('Activo');
    expect(texto).toContain('Revisión anual');
    expect(texto).toContain('Todos');
    expect(texto).toContain('Inactivo');
  });

  it('muestra el mensaje de error del backend si falla la carga inicial', () => {
    const consoleSpy = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    fixture.detectChanges();

    httpMock
      .expectOne('/api/v1/planes')
      .flush({ mensaje: 'Error al consultar planes.' }, { status: 500, statusText: 'Server Error' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Error al consultar planes.');
    consoleSpy.mockRestore();
  });

  it('no envía petición si el formulario es inválido y muestra field-error', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([]);
    fixture.detectChanges();

    component.alternarFormulario();
    fixture.detectChanges();

    component.crear();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.field-error')?.textContent).toContain(
      'El nombre es obligatorio',
    );
    httpMock.expectNone('/api/v1/planes');
  });

  it('rechaza crear un plan sin intervalos mayores a cero sin llamar a la API', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([]);
    fixture.detectChanges();

    component.alternarFormulario();
    component.formulario.patchValue({
      nombre: 'Plan sin intervalos',
      intervaloKm: null,
      intervaloDias: null,
    });
    component.crear();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.alert-error')?.textContent).toContain(
      'al menos un intervalo mayor a cero',
    );
    httpMock.expectNone('/api/v1/planes');
  });

  it('rechaza intervalo igual a cero sin llamar a la API', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([]);
    fixture.detectChanges();

    component.alternarFormulario();
    component.formulario.patchValue({
      nombre: 'Plan inválido',
      intervaloKm: 0,
      intervaloDias: 180,
    });
    component.crear();
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.alert-error')?.textContent).toContain(
      'mayores a cero',
    );
  });

  it('envía POST /api/v1/planes con el payload correcto y recarga la lista', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([]);
    fixture.detectChanges();

    component.alternarFormulario();
    component.formulario.setValue({
      nombre: '  Mantenimiento 10K  ',
      tipoVehiculo: 'CAMIONETA',
      intervaloKm: 10000,
      intervaloDias: 180,
      toleranciaKm: 500,
      activo: true,
    });

    component.crear();

    const postReq = httpMock.expectOne('/api/v1/planes');
    expect(postReq.request.method).toBe('POST');
    expect(postReq.request.body).toEqual({
      nombre: 'Mantenimiento 10K',
      tipoVehiculo: 'CAMIONETA',
      intervaloKm: 10000,
      intervaloDias: 180,
      toleranciaKm: 500,
      activo: true,
    });
    postReq.flush(planesMock[0]);

    const reloadReq = httpMock.expectOne('/api/v1/planes');
    expect(reloadReq.request.method).toBe('GET');
    reloadReq.flush([planesMock[0]]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Plan creado correctamente.');
    expect(fixture.nativeElement.textContent).toContain('Cambio de aceite');
  });

  it('muestra mensaje de error del backend ante 422 al crear', () => {
    const consoleSpy = vi.spyOn(console, 'error').mockImplementation(() => undefined);
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([]);
    fixture.detectChanges();

    component.alternarFormulario();
    component.formulario.patchValue({
      nombre: 'Cambio de aceite',
      intervaloKm: 5000,
    });
    component.crear();

    httpMock
      .expectOne('/api/v1/planes')
      .flush(
        { mensaje: 'Ya existe un plan de mantenimiento con el nombre indicado.' },
        { status: 422, statusText: 'Unprocessable Entity' },
      );
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.alert-error')?.textContent).toContain(
      'Ya existe un plan de mantenimiento con el nombre indicado.',
    );
    consoleSpy.mockRestore();
  });

  it('permite activar o desactivar un plan con PATCH /api/v1/planes/:id/estado', () => {
    fixture.detectChanges();
    httpMock.expectOne('/api/v1/planes').flush([planesMock[0]]);
    fixture.detectChanges();

    component.alternarEstado(planesMock[0]);

    const patchReq = httpMock.expectOne('/api/v1/planes/1/estado?activo=false');
    expect(patchReq.request.method).toBe('PATCH');
    patchReq.flush({ ...planesMock[0], activo: false });

    const reloadReq = httpMock.expectOne('/api/v1/planes');
    reloadReq.flush([{ ...planesMock[0], activo: false }]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Inactivo');
  });
});
