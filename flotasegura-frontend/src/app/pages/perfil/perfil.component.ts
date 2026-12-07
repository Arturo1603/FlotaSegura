import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import {
  CambioPasswordRequest,
  PerfilRequest,
  Usuario,
  UsuarioSesion,
} from '../../core/models';

@Component({
  selector: 'app-perfil',
  imports: [ReactiveFormsModule],
  template: `
    <div class="perfil-grid">
      <section class="card">
        <h2 class="card-title">Mi perfil</h2>

        @if (cargandoPerfil()) {
          <p class="texto-secundario">Cargando perfil…</p>
        } @else {
          <form class="formulario" [formGroup]="perfilForm" (ngSubmit)="guardarPerfil()">
            @if (perfilError()) {
              <div class="alert-error">{{ perfilError() }}</div>
            }
            @if (perfilExito()) {
              <div class="alert-ok">{{ perfilExito() }}</div>
            }

            <div class="campo">
              <label class="label" for="nombres">Nombres</label>
              <input class="input" id="nombres" type="text" formControlName="nombres" />
              @if (perfilForm.get('nombres')?.touched && perfilForm.get('nombres')?.errors?.['required']) {
                <div class="field-error">Los nombres son obligatorios</div>
              }
            </div>

            <div class="campo">
              <label class="label" for="apellidos">Apellidos</label>
              <input class="input" id="apellidos" type="text" formControlName="apellidos" />
              @if (perfilForm.get('apellidos')?.touched && perfilForm.get('apellidos')?.errors?.['required']) {
                <div class="field-error">Los apellidos son obligatorios</div>
              }
            </div>

            <div class="campo">
              <label class="label" for="email">Correo</label>
              <input class="input" id="email" type="email" formControlName="email" />
              @if (perfilForm.get('email')?.touched && perfilForm.get('email')?.errors?.['required']) {
                <div class="field-error">El correo es obligatorio</div>
              }
              @if (perfilForm.get('email')?.touched && perfilForm.get('email')?.errors?.['email']) {
                <div class="field-error">El correo no es válido</div>
              }
            </div>

            <div class="campo">
              <label class="label" for="nroLicencia">Nro. de licencia</label>
              <input class="input" id="nroLicencia" type="text" formControlName="nroLicencia" />
            </div>

            <div class="acciones">
              <button type="submit" class="btn btn-primary" [disabled]="guardandoPerfil()">
                {{ guardandoPerfil() ? 'Guardando…' : 'Guardar cambios' }}
              </button>
            </div>
          </form>
        }
      </section>

      <section class="card">
        <h2 class="card-title">Cambiar contraseña</h2>

        <form class="formulario" [formGroup]="passwordForm" (ngSubmit)="cambiarPassword()">
          @if (passwordError()) {
            <div class="alert-error">{{ passwordError() }}</div>
          }
          @if (passwordExito()) {
            <div class="alert-ok">{{ passwordExito() }}</div>
          }

          <div class="campo campo-ancho">
            <label class="label" for="passwordActual">Contraseña actual</label>
            <input class="input" id="passwordActual" type="password" formControlName="passwordActual" />
            @if (passwordForm.get('passwordActual')?.touched && passwordForm.get('passwordActual')?.errors?.['required']) {
              <div class="field-error">La contraseña actual es obligatoria</div>
            }
          </div>

          <div class="campo campo-ancho">
            <label class="label" for="passwordNueva">Contraseña nueva</label>
            <input class="input" id="passwordNueva" type="password" formControlName="passwordNueva" />
            @if (passwordForm.get('passwordNueva')?.touched && passwordForm.get('passwordNueva')?.errors?.['required']) {
              <div class="field-error">La contraseña nueva es obligatoria</div>
            }
            @if (passwordForm.get('passwordNueva')?.touched && passwordForm.get('passwordNueva')?.errors?.['minlength']) {
              <div class="field-error">Debe tener al menos 8 caracteres</div>
            }
            @if (passwordForm.get('passwordNueva')?.touched && passwordForm.get('passwordNueva')?.errors?.['pattern']) {
              <div class="field-error">Debe incluir al menos una letra y un dígito</div>
            }
          </div>

          <div class="campo campo-ancho">
            <label class="label" for="confirmar">Confirmar contraseña nueva</label>
            <input class="input" id="confirmar" type="password" formControlName="confirmar" />
            @if (passwordForm.get('confirmar')?.touched && passwordForm.get('confirmar')?.errors?.['required']) {
              <div class="field-error">Confirma la contraseña nueva</div>
            }
            @if (passwordForm.get('confirmar')?.touched && passwordForm.get('confirmar')?.errors?.['noCoincide']) {
              <div class="field-error">Las contraseñas no coinciden</div>
            }
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="cambiandoPassword()">
              {{ cambiandoPassword() ? 'Actualizando…' : 'Cambiar contraseña' }}
            </button>
          </div>
        </form>
      </section>
    </div>
  `,
  styles: [
    `
      .perfil-grid {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(320px, 1fr));
        gap: 20px;
        align-items: start;
        max-width: 1000px;
      }

      .formulario {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
        gap: 14px;
        margin-top: 16px;
      }

      .formulario .alert-error,
      .formulario .alert-ok,
      .campo-ancho,
      .acciones {
        grid-column: 1 / -1;
      }

      .acciones {
        display: flex;
        align-items: flex-end;
      }

      .alert-ok {
        padding: 12px 14px;
        border: 1px solid #bbf7d0;
        border-radius: var(--radio-control);
        background: #dcfce7;
        color: #166534;
        font-size: 13px;
        font-weight: 500;
      }

      .texto-secundario {
        color: var(--color-texto-secundario);
      }
    `,
  ],
})
export class PerfilComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  readonly cargandoPerfil = signal(true);
  readonly guardandoPerfil = signal(false);
  readonly perfilError = signal<string | null>(null);
  readonly perfilExito = signal<string | null>(null);

  readonly cambiandoPassword = signal(false);
  readonly passwordError = signal<string | null>(null);
  readonly passwordExito = signal<string | null>(null);

  readonly perfilForm = this.fb.nonNullable.group({
    nombres: ['', [Validators.required]],
    apellidos: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    nroLicencia: [''],
  });

  readonly passwordForm = this.fb.nonNullable.group({
    passwordActual: ['', [Validators.required]],
    passwordNueva: [
      '',
      [
        Validators.required,
        Validators.minLength(8),
        Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/),
      ],
    ],
    confirmar: ['', [Validators.required]],
  });

  constructor() {
    this.cargarPerfil();
  }

  private usuarioId(): number | null {
    return this.auth.usuario()?.id ?? null;
  }

  cargarPerfil(): void {
    const id = this.usuarioId();
    if (id === null) {
      this.cargandoPerfil.set(false);
      this.perfilError.set('No se pudo identificar al usuario de la sesión.');
      return;
    }
    this.cargandoPerfil.set(true);
    this.api.getPerfil(id).subscribe({
      next: (usuario: Usuario) => {
        this.perfilForm.setValue({
          nombres: usuario.nombres,
          apellidos: usuario.apellidos,
          email: usuario.email,
          nroLicencia: usuario.nroLicencia ?? '',
        });
        this.cargandoPerfil.set(false);
      },
      error: (err) => {
        console.error('Error al cargar perfil', err);
        this.perfilError.set('No se pudo cargar el perfil.');
        this.cargandoPerfil.set(false);
      },
    });
  }

  guardarPerfil(): void {
    if (this.perfilForm.invalid) {
      this.perfilForm.markAllAsTouched();
      return;
    }

    const id = this.usuarioId();
    if (id === null) {
      this.perfilError.set('No se pudo identificar al usuario de la sesión.');
      return;
    }

    const valores = this.perfilForm.getRawValue();
    const body: PerfilRequest = {
      usuarioId: id,
      nombres: valores.nombres.trim(),
      apellidos: valores.apellidos.trim(),
      email: valores.email.trim(),
      nroLicencia: valores.nroLicencia.trim() || null,
    };

    this.guardandoPerfil.set(true);
    this.perfilError.set(null);
    this.perfilExito.set(null);

    this.api.updatePerfil(body).subscribe({
      next: (usuario: Usuario) => {
        this.guardandoPerfil.set(false);
        this.perfilExito.set('Perfil actualizado correctamente.');
        this.actualizarSesion(usuario);
      },
      error: (err: unknown) => {
        this.guardandoPerfil.set(false);
        if (err instanceof HttpErrorResponse && err.status === 400) {
          this.perfilError.set('Datos inválidos. Revisa el correo ingresado.');
        } else {
          this.perfilError.set('No se pudo actualizar el perfil. Inténtalo de nuevo.');
        }
        console.error('Error al actualizar perfil', err);
      },
    });
  }

  cambiarPassword(): void {
    const valores = this.passwordForm.getRawValue();
    const confirmarCtrl = this.passwordForm.get('confirmar');
    if (valores.confirmar !== valores.passwordNueva) {
      confirmarCtrl?.setErrors({ ...(confirmarCtrl.errors ?? {}), noCoincide: true });
    } else if (confirmarCtrl?.hasError('noCoincide')) {
      const { noCoincide: _omitido, ...resto } = confirmarCtrl.errors ?? {};
      confirmarCtrl.setErrors(Object.keys(resto).length > 0 ? resto : null);
    }

    if (this.passwordForm.invalid) {
      this.passwordForm.markAllAsTouched();
      return;
    }

    const id = this.usuarioId();
    if (id === null) {
      this.passwordError.set('No se pudo identificar al usuario de la sesión.');
      return;
    }

    const body: CambioPasswordRequest = {
      usuarioId: id,
      passwordActual: valores.passwordActual,
      passwordNueva: valores.passwordNueva,
    };

    this.cambiandoPassword.set(true);
    this.passwordError.set(null);
    this.passwordExito.set(null);

    this.api.cambiarPassword(body).subscribe({
      next: () => {
        this.cambiandoPassword.set(false);
        this.passwordExito.set('Contraseña actualizada correctamente.');
        this.passwordForm.reset();
      },
      error: (err: unknown) => {
        this.cambiandoPassword.set(false);
        if (err instanceof HttpErrorResponse && err.status === 400) {
          this.passwordError.set('La contraseña actual no es correcta o la nueva no es válida.');
        } else {
          this.passwordError.set('No se pudo cambiar la contraseña. Inténtalo de nuevo.');
        }
        console.error('Error al cambiar contraseña', err);
      },
    });
  }

  private actualizarSesion(usuario: Usuario): void {
    const actual = this.auth.usuario();
    const sesionActualizada: UsuarioSesion = {
      id: usuario.id,
      nombres: usuario.nombres,
      apellidos: usuario.apellidos,
      email: usuario.email,
      rol: actual?.rol ?? usuario.rolNombre,
      nroLicencia: usuario.nroLicencia,
    };
    this.auth.updateUsuario(sesionActualizada);
  }
}
