import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { LecturaKilometraje, Vehiculo } from '../core/models';
import { KilometrajeComponent } from './kilometraje.component';

describe('KilometrajeComponent', () => {
  let fixture: ComponentFixture<KilometrajeComponent>;
  let component: KilometrajeComponent;
  let httpMock: HttpTestingController;

  const vehiculoMock: Vehiculo = {
    id: 1,
    placa: 'V1A-723',
    marca: 'Toyota',
    modelo: 'Hilux',
    anio: 2021,
    tipo: 'Camioneta',
    kmActual: 84200,
    estado: 'ACTIVO',
    conductorId: 5,
    conductorNombre: 'Carlos',
  };

  const segundoVehiculoMock: Vehiculo = {
    ...vehiculoMock,
    id: 5,
    placa: 'B5E-671',
    marca: 'Nissan',
    modelo: 'Frontier',
    kmActual: 187400,
  };

  const lecturaMock: LecturaKilometraje = {
    id: 1,
    vehiculoId: 1,
    usuarioId: 5,
    kilometraje: 84200,
    fechaLectura: '2026-11-03T08:10:00',
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [KilometrajeComponent],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    fixture = TestBed.createComponent(KilometrajeComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  function cargarDatos(): void {
    httpMock
      .expectOne('/api/v1/vehiculos/mis-vehiculos')
      .flush([vehiculoMock, segundoVehiculoMock]);

    httpMock.expectOne('/api/v1/vehiculos/1/kilometraje').flush([lecturaMock]);

    fixture.detectChanges();
  }

  it('muestra el estado de carga inicial', () => {
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Cargando vehículos...');

    httpMock.expectOne('/api/v1/vehiculos/mis-vehiculos').flush([]);
  });

  it('muestra un mensaje si el conductor no tiene vehículos asignados', () => {
    httpMock.expectOne('/api/v1/vehiculos/mis-vehiculos').flush([]);

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No tienes vehículos asignados.');
  });

  it('carga los vehículos asignados y su historial', () => {
    cargarDatos();

    expect(component.vehiculos().length).toBe(2);
    expect(component.vehiculoId()).toBe(1);
    expect(component.historial()).toEqual([lecturaMock]);

    expect(component.form.controls.kilometraje.value).toBe(84200);

    expect(fixture.nativeElement.textContent).toContain('84 200 km');

    expect(fixture.nativeElement.querySelectorAll('.barra-valor').length).toBe(1);
  });

  it('muestra el error cuando no puede cargar los vehículos', () => {
    httpMock
      .expectOne('/api/v1/vehiculos/mis-vehiculos')
      .flush({}, { status: 500, statusText: 'Server Error' });

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No se pudieron cargar tus vehículos.');
  });

  it('actualiza el kilometraje y el historial al cambiar de vehículo', () => {
    cargarDatos();

    component.seleccionarVehiculo(5);

    httpMock.expectOne('/api/v1/vehiculos/5/kilometraje').flush([]);

    fixture.detectChanges();

    expect(component.vehiculoId()).toBe(5);

    expect(component.form.controls.kilometraje.value).toBe(187400);

    expect(fixture.nativeElement.textContent).toContain('187 400 km');

    expect(fixture.nativeElement.textContent).toContain(
      'No hay lecturas de kilometraje registradas.',
    );
  });

  it('rechaza un kilometraje menor al último registrado', () => {
    cargarDatos();

    component.form.controls.kilometraje.setValue(84199);
    component.guardar();

    fixture.detectChanges();

    expect(component.form.invalid).toBe(true);

    expect(fixture.nativeElement.querySelector('.field-error')).toBeTruthy();

    httpMock.expectNone('/api/v1/vehiculos/1/kilometraje');
  });

  it('rechaza un kilometraje decimal', () => {
    cargarDatos();

    component.form.controls.kilometraje.setValue(84200.5);
    component.guardar();

    expect(component.form.invalid).toBe(true);

    httpMock.expectNone('/api/v1/vehiculos/1/kilometraje');
  });

  it('registra una lectura y actualiza el historial', () => {
    cargarDatos();

    component.form.controls.kilometraje.setValue(85000);
    component.guardar();

    const peticion = httpMock.expectOne('/api/v1/vehiculos/1/kilometraje');

    expect(peticion.request.method).toBe('POST');

    expect(peticion.request.body).toEqual({
      kilometraje: 85000,
    });

    const nuevaLectura: LecturaKilometraje = {
      ...lecturaMock,
      id: 2,
      kilometraje: 85000,
      fechaLectura: '2026-12-09T10:00:00',
    };

    peticion.flush(nuevaLectura);

    httpMock.expectOne('/api/v1/vehiculos/1/kilometraje').flush([nuevaLectura, lecturaMock]);

    fixture.detectChanges();

    expect(component.vehiculoSeleccionado()?.kmActual).toBe(85000);

    expect(component.historial().length).toBe(2);

    expect(component.guardando()).toBe(false);

    expect(fixture.nativeElement.textContent).toContain('Kilometraje registrado correctamente.');
  });

  it('permite registrar un kilometraje igual al actual', () => {
    cargarDatos();

    component.form.controls.kilometraje.setValue(84200);
    component.guardar();

    const peticion = httpMock.expectOne('/api/v1/vehiculos/1/kilometraje');

    expect(peticion.request.method).toBe('POST');

    expect(peticion.request.body).toEqual({
      kilometraje: 84200,
    });

    peticion.flush({
      ...lecturaMock,
      id: 2,
    });

    httpMock.expectOne('/api/v1/vehiculos/1/kilometraje').flush([lecturaMock]);
  });

  it('muestra el mensaje del backend si rechaza la lectura', () => {
    cargarDatos();

    component.form.controls.kilometraje.setValue(85000);
    component.guardar();

    httpMock.expectOne('/api/v1/vehiculos/1/kilometraje').flush(
      {
        mensaje: 'El kilometraje no puede ser menor al último registrado.',
      },
      {
        status: 422,
        statusText: 'Unprocessable Entity',
      },
    );

    fixture.detectChanges();

    expect(component.guardando()).toBe(false);

    expect(fixture.nativeElement.textContent).toContain(
      'El kilometraje no puede ser menor al último registrado.',
    );
  });

  it('muestra el error cuando no puede cargar el historial', () => {
    httpMock.expectOne('/api/v1/vehiculos/mis-vehiculos').flush([vehiculoMock]);

    httpMock
      .expectOne('/api/v1/vehiculos/1/kilometraje')
      .flush({}, { status: 500, statusText: 'Server Error' });

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No se pudo cargar el historial.');
  });

  it('evita registrar dos veces mientras guarda una lectura', () => {
    cargarDatos();

    component.form.controls.kilometraje.setValue(85000);

    component.guardar();
    component.guardar();

    const peticion = httpMock.expectOne('/api/v1/vehiculos/1/kilometraje');

    peticion.flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.guardando()).toBe(false);
  });
});
