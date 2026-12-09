import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { AlertService } from '../../core/alert.service';
import { Alerta } from '../../core/models';
import { AlertaListComponent } from './alerta-list.component';

describe('AlertaListComponent', () => {
  let fixture: ComponentFixture<AlertaListComponent>;
  let component: AlertaListComponent;
  let httpMock: HttpTestingController;
  let alertService: AlertService;

  const ruta = '/api/v1/alertas';

  const alertaMock: Alerta = {
    id: 1,
    vehiculoId: 1,
    vehiculoPlaca: 'ABC-123',
    tipo: 'DOCUMENTO_VENCIDO',
    nivel: 'ALTA',
    mensaje: 'Documento SOAT vencido.',
    fechaGeneracion: '2026-12-09T06:00:00',
    atendida: false,
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AlertaListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
    alertService = TestBed.inject(AlertService);

    fixture = TestBed.createComponent(AlertaListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock.verify();
  });

  function cargarDatos(alertas: Alerta[] = [alertaMock]): void {
    httpMock.expectOne(`${ruta}?atendida=false`).flush(alertas);
    fixture.detectChanges();
  }

  it('muestra el estado de carga inicial', () => {
    expect(fixture.nativeElement.textContent).toContain('Cargando alertas');

    cargarDatos([]);
  });

  it('muestra las alertas pendientes', () => {
    cargarDatos();

    expect(component.alertas()).toEqual([alertaMock]);

    expect(fixture.nativeElement.textContent).toContain('DOCUMENTO_VENCIDO');

    expect(fixture.nativeElement.textContent).toContain('Alta');
  });

  it('muestra un mensaje si no hay alertas', () => {
    cargarDatos([]);

    expect(fixture.nativeElement.textContent).toContain('No hay alertas pendientes.');
  });

  it('muestra un error si no puede cargar las alertas', () => {
    httpMock
      .expectOne(`${ruta}?atendida=false`)
      .flush({}, { status: 500, statusText: 'Server Error' });

    fixture.detectChanges();

    expect(component.error()).toBe('No se pudieron cargar las alertas.');
  });

  it('permite consultar todas las alertas', () => {
    cargarDatos();

    component.alternarPendientes({
      target: { checked: false },
    } as unknown as Event);

    httpMock.expectOne(ruta).flush([{ ...alertaMock, atendida: true }]);

    expect(component.soloPendientes()).toBe(false);
    expect(component.alertas()[0].atendida).toBe(true);
  });

  it('atiende una alerta y actualiza el contador', () => {
    cargarDatos();

    alertService.alertas.set([alertaMock]);
    alertService.pendientes.set(1);

    component.atender(alertaMock);

    const peticion = httpMock.expectOne(`${ruta}/1/atender`);

    expect(peticion.request.method).toBe('PATCH');

    peticion.flush({
      ...alertaMock,
      atendida: true,
    });

    const consultas = httpMock.match(`${ruta}?atendida=false`);

    expect(consultas.length).toBe(2);

    consultas.forEach((consulta) => consulta.flush([]));

    expect(component.alertas().length).toBe(0);
    expect(alertService.pendientes()).toBe(0);
    expect(component.atendiendo()).toBeNull();
  });

  it('muestra un error si no puede atender la alerta', () => {
    cargarDatos();

    component.atender(alertaMock);

    httpMock.expectOne(`${ruta}/1/atender`).flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.atendiendo()).toBeNull();

    expect(component.error()).toBe('No se pudo atender la alerta. Inténtalo de nuevo.');
  });
});
