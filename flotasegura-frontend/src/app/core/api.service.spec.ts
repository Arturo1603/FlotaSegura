import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ApiService } from './api.service';
import { RepuestoService } from './repuesto.service';

describe('ApiService y RepuestoService', () => {
  let service: ApiService;
  let repuestoService: RepuestoService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });

    service = TestBed.inject(ApiService);
    repuestoService = TestBed.inject(RepuestoService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('permite eliminar un recurso', () => {
    service.del('/repuestos/1').subscribe();

    const peticion = httpMock.expectOne('/api/v1/repuestos/1');

    expect(peticion.request.method).toBe('DELETE');

    peticion.flush(null);
  });

  it('permite crear y actualizar repuestos', () => {
    const body = {
      codigo: 'REP-001',
      nombre: 'Filtro',
      unidadMedida: 'UND',
      stockActual: 10,
      stockMinimo: 5,
      costoUnitario: 35,
    };

    const resultado = {
      ...body,
      id: 1,
      stockBajo: false,
    };

    repuestoService.create(body).subscribe((respuesta) => {
      expect(respuesta).toEqual(resultado);
    });

    const crear = httpMock.expectOne('/api/v1/repuestos');

    expect(crear.request.method).toBe('POST');
    expect(crear.request.body).toEqual(body);

    crear.flush(resultado);

    repuestoService.update(1, body).subscribe((respuesta) => {
      expect(respuesta).toEqual(resultado);
    });

    const actualizar = httpMock.expectOne('/api/v1/repuestos/1');

    expect(actualizar.request.method).toBe('PUT');
    expect(actualizar.request.body).toEqual(body);

    actualizar.flush(resultado);
  });

  it('permite asignar un conductor al vehículo', () => {
    service.asignarRutaVehiculo(1, 5).subscribe();

    const peticion = httpMock.expectOne('/api/v1/vehiculos/1/asignar-ruta');

    expect(peticion.request.method).toBe('PATCH');
    expect(peticion.request.body).toEqual({ conductorId: 5 });

    peticion.flush({});
  });

  it('consulta las fallas de un conductor', () => {
    service.getFallasConductor('5').subscribe((respuesta) => {
      expect(respuesta).toEqual([]);
    });

    const peticion = httpMock.expectOne('/api/v1/fallas?conductorId=5');

    expect(peticion.request.method).toBe('GET');

    peticion.flush([]);
  });

  it('consulta las órdenes de un mecánico', () => {
    service.getOrdenesMecanico('3').subscribe((respuesta) => {
      expect(respuesta).toEqual([]);
    });

    const peticion = httpMock.expectOne('/api/v1/ordenes?mecanicoId=3');

    expect(peticion.request.method).toBe('GET');

    peticion.flush([]);
  });

  it('consulta y registra usuarios', () => {
    service.getUsuarios().subscribe();

    const consulta = httpMock.expectOne('/api/v1/usuarios');

    expect(consulta.request.method).toBe('GET');

    consulta.flush([]);

    const body = {
      rolId: 2,
      nombres: 'Carlos',
      apellidos: 'Rojas',
      email: 'carlos@prueba.pe',
      password: 'PasswordPrueba123',
      nroLicencia: null,
      activo: true,
    };

    service.createUsuario(body).subscribe();

    const crear = httpMock.expectOne('/api/v1/usuarios');

    expect(crear.request.method).toBe('POST');
    expect(crear.request.body).toEqual(body);

    crear.flush({});
  });

  it('consulta y registra roles', () => {
    service.getRoles().subscribe();

    const consulta = httpMock.expectOne('/api/v1/roles');

    expect(consulta.request.method).toBe('GET');

    consulta.flush([]);

    const body = {
      nombre: 'Conductor',
      descripcion: 'Conductor de vehículos',
    };

    service.createRol(body).subscribe();

    const crear = httpMock.expectOne('/api/v1/roles');

    expect(crear.request.method).toBe('POST');
    expect(crear.request.body).toEqual(body);

    crear.flush({});
  });

  it('actualiza un plan de mantenimiento', () => {
    const body = {
      nombre: 'Mantenimiento preventivo',
      tipoVehiculo: 'Camioneta',
      intervaloKm: 10000,
      intervaloDias: 180,
      toleranciaKm: 500,
      activo: true,
    };

    service.updatePlan(1, body).subscribe();

    const peticion = httpMock.expectOne('/api/v1/planes/1');

    expect(peticion.request.method).toBe('PUT');
    expect(peticion.request.body).toEqual(body);

    peticion.flush({});
  });

  it('registra un reporte de falla', () => {
    const body = {
      vehiculoId: 1,
      conductorId: 5,
      descripcion: 'Falla de motor',
      severidad: 'ALTA',
      fotoUrl: null,
      estado: 'PENDIENTE',
    };

    service.createFalla(body).subscribe();

    const peticion = httpMock.expectOne('/api/v1/fallas');

    expect(peticion.request.method).toBe('POST');
    expect(peticion.request.body).toEqual(body);

    peticion.flush({});
  });

  it('consulta y actualiza el perfil', () => {
    service.getPerfil(1).subscribe();

    const consulta = httpMock.expectOne('/api/v1/auth/me/1');

    expect(consulta.request.method).toBe('GET');

    consulta.flush({});

    const body = {
      usuarioId: 1,
      nombres: 'Rosa',
      apellidos: 'Vargas',
      email: 'rosa@prueba.pe',
      nroLicencia: null,
    };

    service.updatePerfil(body).subscribe();

    const actualizar = httpMock.expectOne('/api/v1/auth/perfil');

    expect(actualizar.request.method).toBe('PUT');
    expect(actualizar.request.body).toEqual(body);

    actualizar.flush({});
  });

  it('permite cambiar la contraseña', () => {
    const body = {
      usuarioId: 1,
      passwordActual: 'Prueba123',
      passwordNueva: 'NuevaPrueba123',
    };

    service.cambiarPassword(body).subscribe((respuesta) => {
      expect(respuesta.mensaje).toBe('Contraseña actualizada');
    });

    const peticion = httpMock.expectOne('/api/v1/auth/password');

    expect(peticion.request.method).toBe('PUT');
    expect(peticion.request.body).toEqual(body);

    peticion.flush({ mensaje: 'Contraseña actualizada' });
  });
});
