import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { AuthService } from '../../core/auth.service';
import { Rol, Usuario } from '../../core/models';
import { UsuarioListComponent } from './usuario-list.component';

// HU02: gestión de usuarios (crear, editar, activar/desactivar y filtrar por rol).
describe('UsuarioListComponent', () => {
  let fixture: ComponentFixture<UsuarioListComponent>;
  let component: UsuarioListComponent;
  let httpMock: HttpTestingController;

  const roles: Rol[] = [
    { id: 1, nombre: 'Administrador', descripcion: null },
    { id: 4, nombre: 'Conductor', descripcion: null },
  ];
  const rosa: Usuario = {
    id: 1, nombres: 'Rosa', apellidos: 'Vargas', email: 'rosa.vargas@flotasegura.pe',
    nroLicencia: null, activo: true, fechaCreacion: null, rolId: 1, rolNombre: 'Administrador',
  };
  const carlos: Usuario = {
    id: 5, nombres: 'Carlos', apellidos: 'Rojas', email: 'carlos.rojas@flotasegura.pe',
    nroLicencia: 'Q-1', activo: true, fechaCreacion: null, rolId: 4, rolNombre: 'Conductor',
  };
  const ana: Usuario = { ...carlos, id: 6, nombres: 'Ana', apellidos: 'Gutiérrez', email: 'ana@flotasegura.pe', activo: false };

  beforeEach(async () => {
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [UsuarioListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    TestBed.inject(AuthService).usuario.set({
      id: 1, nombres: 'Rosa', apellidos: 'Vargas', email: 'rosa.vargas@flotasegura.pe',
      rol: 'Administrador', nroLicencia: null,
    });
    fixture = TestBed.createComponent(UsuarioListComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    httpMock.expectOne('/api/v1/usuarios').flush([rosa, carlos, ana]);
    httpMock.expectOne('/api/v1/roles').flush(roles);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock?.verify();
    TestBed.resetTestingModule();
  });

  function texto(): string {
    return fixture.nativeElement.textContent as string;
  }

  function llenar(valores: Partial<{ rolId: number; nombres: string; apellidos: string; email: string; password: string }>): void {
    component.formulario.patchValue(valores);
  }

  it('lista los usuarios con su estado', () => {
    expect(component.usuarios().length).toBe(3);
    expect(texto()).toContain('carlos.rojas@flotasegura.pe');
    expect(texto()).toContain('Inactivo');
  });

  it('filtra por rol y por texto', () => {
    component.filtrarPorRol({ target: { value: '4' } } as unknown as Event);
    expect(component.usuariosFiltrados().map((u) => u.id)).toEqual([5, 6]);

    component.buscar({ target: { value: 'ana' } } as unknown as Event);
    expect(component.usuariosFiltrados().map((u) => u.id)).toEqual([6]);

    component.buscar({ target: { value: 'nadie' } } as unknown as Event);
    fixture.detectChanges();
    expect(texto()).toContain('Ningún usuario coincide con el filtro.');
  });

  it('crea un usuario con contraseña obligatoria', () => {
    component.alternarFormulario();
    llenar({ rolId: 4, nombres: 'Luis', apellidos: 'Huamán', email: 'luis@flotasegura.pe', password: '' });
    component.guardar();
    httpMock.expectNone('/api/v1/usuarios');
    expect(component.formulario.controls.password.errors?.['required']).toBe(true);

    llenar({ password: 'Clave2026' });
    component.guardar();
    const req = httpMock.expectOne((r) => r.method === 'POST' && r.url === '/api/v1/usuarios');
    expect(req.request.body.password).toBe('Clave2026');
    req.flush({ ...carlos, id: 7 });
    httpMock.expectOne('/api/v1/usuarios').flush([rosa, carlos, ana]);

    expect(component.mostrarFormulario()).toBe(false);
    expect(component.mensaje()).toBe('Usuario creado correctamente.');
  });

  it('rechaza contraseñas sin números', () => {
    component.alternarFormulario();
    llenar({ rolId: 4, nombres: 'Luis', apellidos: 'Huamán', email: 'luis@flotasegura.pe', password: 'solotexto' });
    component.guardar();

    httpMock.expectNone('/api/v1/usuarios');
    expect(component.formulario.controls.password.errors?.['pattern']).toBeTruthy();
  });

  it('edita un usuario sin cambiar la contraseña', () => {
    component.editar(carlos);
    expect(component.editando()).toEqual(carlos);
    expect(component.formulario.controls.email.value).toBe('carlos.rojas@flotasegura.pe');

    llenar({ nombres: 'Carlos Enrique' });
    component.guardar();
    const req = httpMock.expectOne('/api/v1/usuarios/5');
    expect(req.request.method).toBe('PUT');
    expect(req.request.body.password).toBeNull();
    expect(req.request.body.nombres).toBe('Carlos Enrique');
    req.flush({ ...carlos, nombres: 'Carlos Enrique' });
    httpMock.expectOne('/api/v1/usuarios').flush([rosa, carlos, ana]);

    expect(component.mensaje()).toBe('Usuario actualizado correctamente.');
  });

  it('muestra el mensaje del backend si el correo ya existe', () => {
    component.editar(carlos);
    component.guardar();
    httpMock
      .expectOne('/api/v1/usuarios/5')
      .flush({ mensaje: 'Ya existe un usuario con el correo electrónico indicado.' }, { status: 422, statusText: 'Unprocessable' });

    expect(component.error()).toBe('Ya existe un usuario con el correo electrónico indicado.');
    expect(component.guardando()).toBe(false);
  });

  it('usa mensajes por defecto si el error no trae detalle', () => {
    component.alternarFormulario();
    llenar({ rolId: 4, nombres: 'Luis', apellidos: 'Huamán', email: 'luis@flotasegura.pe', password: 'Clave2026' });
    component.guardar();
    httpMock.expectOne('/api/v1/usuarios').flush(null, { status: 400, statusText: 'Bad Request' });
    expect(component.error()).toContain('Datos inválidos');

    component.guardar();
    httpMock.expectOne('/api/v1/usuarios').flush(null, { status: 500, statusText: 'Error' });
    expect(component.error()).toBe('No se pudo crear el usuario.');
  });

  it('desactiva y activa usuarios', () => {
    component.cambiarEstado(carlos);
    const req = httpMock.expectOne('/api/v1/usuarios/5/estado');
    expect(req.request.method).toBe('PATCH');
    expect(req.request.body).toEqual({ activo: false });
    req.flush({ ...carlos, activo: false });

    expect(component.usuarios().find((u) => u.id === 5)?.activo).toBe(false);
    expect(component.mensaje()).toBe('Carlos Rojas quedó inactivo.');

    component.cambiarEstado(ana);
    httpMock.expectOne('/api/v1/usuarios/6/estado').flush({ ...ana, activo: true });
    expect(component.mensaje()).toBe('Ana Gutiérrez quedó activo.');
  });

  it('no deja desactivar la propia cuenta', () => {
    expect(component.esUsuarioActual(rosa)).toBe(true);
    const botones = fixture.nativeElement.querySelectorAll('button.estado') as NodeListOf<HTMLButtonElement>;
    expect(botones[0].disabled).toBe(true);
    expect(botones[1].disabled).toBe(false);
  });

  it('muestra el error del backend al cambiar el estado', () => {
    component.cambiarEstado(rosa);
    httpMock
      .expectOne('/api/v1/usuarios/1/estado')
      .flush({ mensaje: 'No puedes desactivar tu propia cuenta.' }, { status: 422, statusText: 'Unprocessable' });
    fixture.detectChanges();

    expect(texto()).toContain('No puedes desactivar tu propia cuenta.');
  });

  it('cancelar cierra el formulario', () => {
    component.alternarFormulario();
    expect(component.mostrarFormulario()).toBe(true);
    component.alternarFormulario();
    expect(component.mostrarFormulario()).toBe(false);
  });
});

describe('UsuarioListComponent con errores de carga', () => {
  afterEach(() => TestBed.resetTestingModule());

  it('avisa si no se pudieron cargar usuarios ni roles', async () => {
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [UsuarioListComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();
    const fixture = TestBed.createComponent(UsuarioListComponent);
    const httpMock = TestBed.inject(HttpTestingController);
    httpMock.expectOne('/api/v1/usuarios').flush(null, { status: 500, statusText: 'Error' });
    httpMock.expectOne('/api/v1/roles').flush(null, { status: 500, statusText: 'Error' });

    expect(fixture.componentInstance.cargando()).toBe(false);
    expect(fixture.componentInstance.errorLista()).toBeTruthy();
    httpMock.verify();
  });
});
