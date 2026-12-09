import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter, Router } from '@angular/router';
import { vi } from 'vitest';
import { Vehiculo } from '../core/models';
import { FormularioVehiculoComponent } from './formulario-vehiculo.component';

describe('FormularioVehiculoComponent', () => {
  let fixture: ComponentFixture<FormularioVehiculoComponent>;
  let component: FormularioVehiculoComponent;
  let httpMock: HttpTestingController;

  const conductoresMock = [{ id: 5, nombre: 'Carlos Rojas' }];

  const vehiculoMock: Vehiculo = {
    id: 1,
    placa: 'ABC-123',
    marca: 'Toyota',
    modelo: 'Hilux',
    anio: 2020,
    tipo: 'CAMIONETA',
    kmActual: 15000,
    estado: 'ACTIVO',
    conductorId: 5,
    conductorNombre: 'Carlos',
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [FormularioVehiculoComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
  });

  function crearComponente(id?: number): void {
    const route = TestBed.inject(ActivatedRoute);

    vi.spyOn(route.snapshot, 'paramMap', 'get').mockReturnValue(
      convertToParamMap(id === undefined ? {} : { id: String(id) }),
    );

    fixture = TestBed.createComponent(FormularioVehiculoComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  function completarFormulario(): void {
    component.form.patchValue({
      placa: 'abc-123',
      marca: 'Toyota',
      modelo: 'Hilux',
      anio: 2020,
      tipo: 'CAMIONETA',
      kmActual: 15000,
      conductorId: 5,
    });
  }

  it('muestra el estado de carga y recupera los conductores', () => {
    crearComponente();

    expect(fixture.nativeElement.textContent).toContain('Cargando información...');

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    fixture.detectChanges();

    expect(component.cargando()).toBe(false);
    expect(component.conductores()).toEqual(conductoresMock);

    expect(fixture.nativeElement.textContent).toContain('Carlos Rojas');
  });

  it('no guarda un formulario inválido', () => {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush([]);

    component.guardar();
    fixture.detectChanges();

    expect(component.form.invalid).toBe(true);

    expect(fixture.nativeElement.querySelector('.field-error')).toBeTruthy();

    httpMock.expectNone('/api/v1/vehiculos');
  });

  it('rechaza un año futuro y un kilometraje negativo', () => {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    completarFormulario();

    component.form.controls.anio.setValue(component.anioActual + 1);

    component.form.controls.kmActual.setValue(-100);

    component.guardar();
    fixture.detectChanges();

    expect(component.form.controls.anio.invalid).toBe(true);
    expect(component.form.controls.kmActual.invalid).toBe(true);

    httpMock.expectNone('/api/v1/vehiculos');
  });

  it('registra un vehículo y vuelve al listado', () => {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    const router = TestBed.inject(Router);

    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    completarFormulario();
    component.guardar();

    const peticion = httpMock.expectOne('/api/v1/vehiculos');

    expect(peticion.request.method).toBe('POST');

    expect(peticion.request.body).toEqual({
      placa: 'ABC-123',
      marca: 'Toyota',
      modelo: 'Hilux',
      anio: 2020,
      tipo: 'CAMIONETA',
      kmActual: 15000,
      conductorId: 5,
      estado: null,
    });

    peticion.flush(vehiculoMock);

    expect(component.guardando()).toBe(false);
    expect(navegar).toHaveBeenCalledWith(['/vehiculos']);
  });

  it('carga y actualiza un vehículo existente', () => {
    crearComponente(1);

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    httpMock.expectOne('/api/v1/vehiculos/1').flush(vehiculoMock);

    const router = TestBed.inject(Router);

    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    expect(component.form.controls.placa.value).toBe('ABC-123');

    expect(component.form.controls.kmActual.disabled).toBe(true);

    component.form.controls.marca.setValue('Nissan');

    component.guardar();

    const peticion = httpMock.expectOne('/api/v1/vehiculos/1');

    expect(peticion.request.method).toBe('PUT');
    expect(peticion.request.body.marca).toBe('Nissan');
    expect(peticion.request.body.kmActual).toBe(15000);
    expect(peticion.request.body.estado).toBeNull();

    peticion.flush({
      ...vehiculoMock,
      marca: 'Nissan',
    });

    expect(navegar).toHaveBeenCalledWith(['/vehiculos']);
  });

  it('muestra el mensaje del backend al registrar una placa duplicada', () => {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    completarFormulario();
    component.guardar();

    httpMock
      .expectOne('/api/v1/vehiculos')
      .flush(
        { mensaje: 'Ya existe un vehículo con la placa indicada.' },
        { status: 422, statusText: 'Unprocessable Entity' },
      );

    fixture.detectChanges();

    expect(component.guardando()).toBe(false);

    expect(fixture.nativeElement.textContent).toContain(
      'Ya existe un vehículo con la placa indicada.',
    );
  });

  it('muestra un error cuando no puede cargar los conductores', () => {
    crearComponente();

    httpMock
      .expectOne('/api/v1/vehiculos/conductores')
      .flush({}, { status: 500, statusText: 'Server Error' });

    fixture.detectChanges();

    expect(component.errorCarga()).toBe(true);
    expect(component.cargando()).toBe(false);

    expect(fixture.nativeElement.textContent).toContain(
      'No se pudo cargar la información del vehículo.',
    );
  });

  it('evita enviar dos veces el formulario mientras guarda', () => {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    completarFormulario();

    component.guardar();
    component.guardar();

    const peticion = httpMock.expectOne('/api/v1/vehiculos');

    peticion.flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.guardando()).toBe(false);
    expect(component.error()).toBe('No se pudo guardar el vehículo.');
  });

  it('permite ingresar a los documentos del vehículo editado', () => {
    crearComponente(1);

    httpMock.expectOne('/api/v1/vehiculos/conductores').flush(conductoresMock);

    httpMock.expectOne('/api/v1/vehiculos/1').flush(vehiculoMock);

    fixture.detectChanges();

    const enlace = fixture.nativeElement.querySelector(
      'a[href*="/documentos"]',
    ) as HTMLAnchorElement;

    expect(enlace).toBeTruthy();
    expect(enlace.getAttribute('href')).toContain('vehiculoId=1');
  });
});
