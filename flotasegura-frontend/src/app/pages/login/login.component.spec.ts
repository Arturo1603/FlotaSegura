import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { LoginComponent } from './login.component';

// HU01: inicio de sesión con JWT y bloqueo tras intentos fallidos.
describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let component: LoginComponent;
  let httpMock: HttpTestingController;
  let router: Router;

  beforeEach(async () => {
    localStorage.clear();
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    }).compileComponents();

    fixture = TestBed.createComponent(LoginComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    router = TestBed.inject(Router);
    vi.spyOn(router, 'navigate').mockResolvedValue(true);
    fixture.detectChanges();
  });

  afterEach(() => {
    httpMock?.verify();
    TestBed.resetTestingModule();
    localStorage.clear();
  });

  function ingresarCon(email: string, password: string): void {
    component.formulario.setValue({ email, password });
    component.ingresar();
  }

  function responderError(status: number, body: { mensaje: string } | null = null): void {
    httpMock.expectOne('/api/v1/auth/login').flush(body, { status, statusText: 'Error' });
    fixture.detectChanges();
  }

  it('no envía la petición si el formulario es inválido', () => {
    ingresarCon('no-es-correo', '');

    httpMock.expectNone('/api/v1/auth/login');
    expect(component.formulario.touched).toBe(true);
  });

  it('inicia sesión, guarda el token y navega al dashboard', () => {
    ingresarCon('rosa.vargas@flotasegura.pe', 'FlotaSegura2026');

    const req = httpMock.expectOne('/api/v1/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ email: 'rosa.vargas@flotasegura.pe', password: 'FlotaSegura2026' });
    req.flush({
      token: 'jwt.de.prueba',
      tokenType: 'Bearer',
      expiresIn: 3600,
      usuario: { id: 1, nombres: 'Rosa', apellidos: 'Vargas', email: 'rosa.vargas@flotasegura.pe', rol: 'Administrador' },
    });

    expect(component.cargando()).toBe(false);
    expect(component.error()).toBeNull();
    expect(localStorage.getItem('flotasegura.session')).toContain('jwt.de.prueba');
    expect(router.navigate).toHaveBeenCalledWith(['/dashboard']);
  });

  it('muestra el mensaje del backend cuando la cuenta está bloqueada (423)', () => {
    ingresarCon('carlos.rojas@flotasegura.pe', 'incorrecta1');
    responderError(423, { mensaje: 'Cuenta bloqueada. Inténtalo en 15 minutos.' });

    expect(component.error()).toBe('Cuenta bloqueada. Inténtalo en 15 minutos.');
    expect(fixture.nativeElement.querySelector('[role="alert"]')?.textContent).toContain('Cuenta bloqueada');
  });

  it('usa un mensaje por defecto si el 423 no trae detalle', () => {
    ingresarCon('carlos.rojas@flotasegura.pe', 'incorrecta1');
    responderError(423);

    expect(component.error()).toBe('Cuenta bloqueada temporalmente por intentos fallidos.');
  });

  it('indica credenciales incorrectas ante un 401', () => {
    ingresarCon('carlos.rojas@flotasegura.pe', 'incorrecta1');
    responderError(401);

    expect(component.error()).toContain('Correo o contraseña incorrectos');
    expect(router.navigate).not.toHaveBeenCalled();
  });

  it('indica que no hay conexión ante un error de red', () => {
    ingresarCon('carlos.rojas@flotasegura.pe', 'FlotaSegura2026');
    httpMock.expectOne('/api/v1/auth/login').error(new ProgressEvent('error'));

    expect(component.error()).toContain('No se pudo conectar');
  });

  it('muestra un error genérico para otros estados', () => {
    ingresarCon('carlos.rojas@flotasegura.pe', 'FlotaSegura2026');
    responderError(500);

    expect(component.error()).toContain('Ocurrió un error');
  });
});
