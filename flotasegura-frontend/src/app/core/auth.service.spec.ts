import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Router, provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { AuthService } from './auth.service';
import { Sesion } from './models';

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;
  let router: Router;

  const clave = 'flotasegura.session';

  const sesionMock: Sesion = {
    token: 'jwt.prueba',
    tokenType: 'Bearer',
    usuario: {
      id: 1,
      nombres: 'Rosa',
      apellidos: 'Vargas',
      email: 'rosa@prueba.pe',
      rol: 'Administrador',
      nroLicencia: null,
    },
  };

  beforeEach(() => {
    localStorage.clear();

    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });

    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
  });

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
    vi.restoreAllMocks();
  });

  function restaurarSesion(): void {
    localStorage.setItem(clave, JSON.stringify(sesionMock));
    service.restore();
  }

  it('inicia sin una sesión activa', () => {
    expect(service.isLoggedIn()).toBe(false);
    expect(service.nombreCompleto()).toBe('');
    expect(service.iniciales()).toBe('');
    expect(service.rol()).toBeNull();
    expect(service.isAdmin()).toBe(false);
    expect(service.hasAnyRole('Administrador')).toBe(false);
  });

  it('restaura una sesión válida', () => {
    restaurarSesion();

    expect(service.isLoggedIn()).toBe(true);
    expect(service.token()).toBe('jwt.prueba');
    expect(service.usuario()).toEqual(sesionMock.usuario);
    expect(service.nombreCompleto()).toBe('Rosa Vargas');
    expect(service.iniciales()).toBe('RV');
    expect(service.isAdmin()).toBe(true);
    expect(service.hasAnyRole('Administrador')).toBe(true);
    expect(service.hasAnyRole('Conductor')).toBe(false);
  });

  it('descarta una sesión corrupta', () => {
    localStorage.setItem(clave, 'json-invalido');

    service.restore();

    expect(localStorage.getItem(clave)).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  it('descarta una sesión incompleta', () => {
    localStorage.setItem(clave, JSON.stringify({ token: 'jwt' }));

    service.restore();

    expect(localStorage.getItem(clave)).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  it('actualiza los datos del usuario autenticado', () => {
    restaurarSesion();

    const usuario = {
      ...sesionMock.usuario,
      nombres: 'Rosa Maria',
      rol: 'Jefe de Flota',
    };

    service.updateUsuario(usuario);

    expect(service.usuario()).toEqual(usuario);
    expect(service.nombreCompleto()).toBe('Rosa Maria Vargas');
    expect(service.rol()).toBe('Jefe de Flota');
    expect(service.isAdmin()).toBe(false);
    expect(localStorage.getItem(clave)).toContain('Rosa Maria');
  });

  it('no actualiza el usuario cuando no existe sesión', () => {
    service.updateUsuario(sesionMock.usuario);

    expect(service.usuario()).toBeNull();
    expect(localStorage.getItem(clave)).toBeNull();
  });

  it('cierra la sesión y redirige al login', () => {
    restaurarSesion();

    const navegar = vi.spyOn(router, 'navigate').mockResolvedValue(true);

    service.logout();

    expect(service.usuario()).toBeNull();
    expect(service.token()).toBeNull();
    expect(service.sesion()).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
    expect(localStorage.getItem(clave)).toBeNull();
    expect(navegar).toHaveBeenCalledWith(['/login']);
  });
});
