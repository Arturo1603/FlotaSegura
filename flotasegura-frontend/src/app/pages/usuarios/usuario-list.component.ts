import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { Rol, Usuario, UsuarioRequest } from '../../core/models';

@Component({
  selector: 'app-usuario-list',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Usuarios</h2>
        <button type="button" class="btn btn-secondary" (click)="alternarFormulario()">
          <span class="material-symbols-outlined">{{ mostrarFormulario() ? 'close' : 'add' }}</span>
          {{ mostrarFormulario() ? 'Cancelar' : 'Nuevo usuario' }}
        </button>
      </div>

      @if (mostrarFormulario()) {
        <form class="formulario" [formGroup]="formulario" (ngSubmit)="crear()">
          @if (error()) {
            <div class="alert-error">{{ error() }}</div>
          }
          @if (exito()) {
            <div class="alert-ok">{{ exito() }}</div>
          }

          <div class="campo">
            <label class="label" for="rolId">Rol</label>
            <select class="input" id="rolId" formControlName="rolId">
              <option [ngValue]="null">Seleccionar rol</option>
              @for (rol of roles(); track rol.id) {
                <option [ngValue]="rol.id">{{ rol.nombre }}</option>
              }
            </select>
            @if (formulario.get('rolId')?.touched && formulario.get('rolId')?.errors?.['required']) {
              <div class="field-error">El rol es obligatorio</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="nombres">Nombres</label>
            <input class="input" id="nombres" type="text" formControlName="nombres" />
            @if (formulario.get('nombres')?.touched && formulario.get('nombres')?.errors?.['required']) {
              <div class="field-error">Los nombres son obligatorios</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="apellidos">Apellidos</label>
            <input class="input" id="apellidos" type="text" formControlName="apellidos" />
            @if (formulario.get('apellidos')?.touched && formulario.get('apellidos')?.errors?.['required']) {
              <div class="field-error">Los apellidos son obligatorios</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="email">Correo</label>
            <input class="input" id="email" type="email" formControlName="email" />
            @if (formulario.get('email')?.touched && formulario.get('email')?.errors?.['required']) {
              <div class="field-error">El correo es obligatorio</div>
            }
            @if (formulario.get('email')?.touched && formulario.get('email')?.errors?.['email']) {
              <div class="field-error">El correo no es válido</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="password">Contraseña</label>
            <input class="input" id="password" type="password" formControlName="password" />
            @if (formulario.get('password')?.touched && formulario.get('password')?.errors?.['required']) {
              <div class="field-error">La contraseña es obligatoria</div>
            }
            @if (formulario.get('password')?.touched && formulario.get('password')?.errors?.['minlength']) {
              <div class="field-error">Mínimo 8 caracteres</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="nroLicencia">Nro. de licencia</label>
            <input class="input" id="nroLicencia" type="text" formControlName="nroLicencia" />
          </div>

          <div class="campo campo-check">
            <label class="check">
              <input type="checkbox" formControlName="activo" />
              <span>Activo</span>
            </label>
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">
              {{ guardando() ? 'Guardando…' : 'Crear usuario' }}
            </button>
          </div>
        </form>
      }

      @if (cargando()) {
        <p class="texto-secundario">Cargando usuarios…</p>
      } @else if (usuarios().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">group</span>
          <p>No hay usuarios registrados.</p>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Nombres</th>
                <th>Apellidos</th>
                <th>Correo</th>
                <th>Rol</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              @for (usuario of usuarios(); track usuario.id) {
                <tr>
                  <td>{{ usuario.nombres }}</td>
                  <td>{{ usuario.apellidos }}</td>
                  <td>{{ usuario.email }}</td>
                  <td>{{ usuario.rolNombre }}</td>
                  <td>
                    @if (usuario.activo) {
                      <span class="badge badge-green">Activo</span>
                    } @else {
                      <span class="badge badge-gray">Inactivo</span>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      }
    </section>
  `,
  styles: [
    `
      .cabecera {
        display: flex;
        justify-content: space-between;
        align-items: center;
        margin-bottom: 16px;
      }

      .formulario {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
        gap: 14px;
        padding: 16px;
        margin-bottom: 20px;
        background: var(--color-fondo);
        border: 1px solid var(--color-borde);
        border-radius: var(--radio-control);
      }

      .formulario .alert-error,
      .formulario .alert-ok {
        grid-column: 1 / -1;
      }

      .campo-check {
        display: flex;
        align-items: flex-end;
      }

      .check {
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: 14px;
        color: var(--color-texto);
        cursor: pointer;
      }

      .check input {
        width: 16px;
        height: 16px;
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

      .tabla-scroll {
        overflow-x: auto;
      }
    `,
  ],
})
export class UsuarioListComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly usuarios = signal<Usuario[]>([]);
  readonly roles = signal<Rol[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    rolId: [null as number | null, [Validators.required]],
    nombres: ['', [Validators.required]],
    apellidos: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8)]],
    nroLicencia: [''],
    activo: [true],
  });

  constructor() {
    this.cargarUsuarios();
    this.api.getRoles().subscribe({
      next: (roles) => this.roles.set(roles),
      error: (err) => console.error('Error al cargar roles', err),
    });
  }

  cargarUsuarios(): void {
    this.cargando.set(true);
    this.api.getUsuarios().subscribe({
      next: (usuarios) => {
        this.usuarios.set(usuarios);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar usuarios', err);
        this.error.set('No se pudieron cargar los usuarios.');
        this.cargando.set(false);
      },
    });
  }

  alternarFormulario(): void {
    this.mostrarFormulario.update((abierto) => !abierto);
    this.error.set(null);
    this.exito.set(null);
  }

  crear(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const valores = this.formulario.getRawValue();
    const body: UsuarioRequest = {
      rolId: valores.rolId!,
      nombres: valores.nombres.trim(),
      apellidos: valores.apellidos.trim(),
      email: valores.email.trim(),
      password: valores.password,
      nroLicencia: valores.nroLicencia.trim() || null,
      activo: valores.activo,
    };

    this.guardando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.api.createUsuario(body).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set('Usuario creado correctamente.');
        this.formulario.reset({ rolId: null, activo: true });
        this.cargarUsuarios();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        if (err instanceof HttpErrorResponse && err.status === 400) {
          this.error.set('Datos inválidos. Verifica el correo y la contraseña.');
        } else {
          this.error.set('No se pudo crear el usuario. Inténtalo de nuevo.');
        }
        console.error('Error al crear usuario', err);
      },
    });
  }
}
