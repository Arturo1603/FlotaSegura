import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap, provideRouter } from '@angular/router';
import { RecuperarComponent } from './recuperar.component';

// HU03: recuperación de contraseña con enlace de un solo uso.
describe('RecuperarComponent', () => {
  let fixture: ComponentFixture<RecuperarComponent>;
  let component: RecuperarComponent;
  let httpMock: HttpTestingController;

  async function crear(token: string | null): Promise<void> {
    TestBed.resetTestingModule();
    await TestBed.configureTestingModule({
      imports: [RecuperarComponent],
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    })
      .overrideProvider(ActivatedRoute, {
        useValue: { snapshot: { queryParamMap: convertToParamMap(token ? { token } : {}) } },
      })
      .compileComponents();

    fixture = TestBed.createComponent(RecuperarComponent);
    component = fixture.componentInstance;
    httpMock = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
  }

  afterEach(() => {
    httpMock?.verify();
    TestBed.resetTestingModule();
  });

  describe('sin token (solicitar enlace)', () => {
    beforeEach(() => crear(null));

    it('muestra el formulario de correo', () => {
      expect(component.token()).toBeNull();
      expect(fixture.nativeElement.querySelector('input[type="email"]')).not.toBeNull();
    });

    it('no envía la petición con un correo inválido', () => {
      component.formulario.setValue({ email: 'mal' });
      component.recuperar();

      httpMock.expectNone('/api/v1/auth/recuperar');
      expect(component.formulario.touched).toBe(true);
    });

    it('envía el correo y muestra el mensaje del backend', () => {
      component.formulario.setValue({ email: 'carlos.rojas@flotasegura.pe' });
      component.recuperar();

      const req = httpMock.expectOne('/api/v1/auth/recuperar');
      expect(req.request.body).toEqual({ email: 'carlos.rojas@flotasegura.pe' });
      req.flush({ mensaje: 'Si el correo existe, te enviamos un enlace.' });

      expect(component.cargando()).toBe(false);
      expect(component.mensaje()).toBe('Si el correo existe, te enviamos un enlace.');
    });

    it('indica que no hay conexión ante un error de red', () => {
      component.formulario.setValue({ email: 'carlos.rojas@flotasegura.pe' });
      component.recuperar();
      httpMock.expectOne('/api/v1/auth/recuperar').error(new ProgressEvent('error'));

      expect(component.error()).toContain('No se pudo conectar');
    });

    it('muestra un error genérico para otros estados', () => {
      component.formulario.setValue({ email: 'carlos.rojas@flotasegura.pe' });
      component.recuperar();
      httpMock.expectOne('/api/v1/auth/recuperar').flush(null, { status: 500, statusText: 'Error' });

      expect(component.error()).toContain('No se pudo procesar');
    });

    it('no restablece si no hay token', () => {
      component.restablecer();

      httpMock.expectNone('/api/v1/auth/restablecer');
    });
  });

  describe('con token (nueva contraseña)', () => {
    beforeEach(() => crear('token-123'));

    it('lee el token de la URL', () => {
      expect(component.token()).toBe('token-123');
    });

    it('exige al menos 8 caracteres con letras y números', () => {
      component.formularioClave.setValue({ passwordNueva: 'solotexto' });
      component.restablecer();

      httpMock.expectNone('/api/v1/auth/restablecer');
      expect(component.formularioClave.invalid).toBe(true);
    });

    it('restablece la contraseña y bloquea el formulario', () => {
      component.formularioClave.setValue({ passwordNueva: 'NuevaClave2026' });
      component.restablecer();

      const req = httpMock.expectOne('/api/v1/auth/restablecer');
      expect(req.request.body).toEqual({ token: 'token-123', passwordNueva: 'NuevaClave2026' });
      req.flush({ mensaje: 'Contraseña actualizada.' });

      expect(component.mensaje()).toBe('Contraseña actualizada.');
      expect(component.formularioClave.disabled).toBe(true);
    });

    it('muestra el mensaje del backend si el token venció', () => {
      component.formularioClave.setValue({ passwordNueva: 'NuevaClave2026' });
      component.restablecer();
      httpMock
        .expectOne('/api/v1/auth/restablecer')
        .flush({ mensaje: 'El enlace expiró.' }, { status: 422, statusText: 'Unprocessable' });

      expect(component.error()).toBe('El enlace expiró.');
    });

    it('usa un mensaje por defecto si el error no trae detalle', () => {
      component.formularioClave.setValue({ passwordNueva: 'NuevaClave2026' });
      component.restablecer();
      httpMock.expectOne('/api/v1/auth/restablecer').error(new ProgressEvent('error'));

      expect(component.error()).toContain('Solicita un nuevo enlace');
    });
  });
});
