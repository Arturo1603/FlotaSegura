import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { Rol, Usuario, UsuarioRequest } from '../../core/models';

/** Mínimo 8 caracteres con letras y números (misma regla que el backend). */
const PATRON_CLAVE = /^(?=.*[A-Za-z])(?=.*\d).+$/;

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

      @if (!mostrarFormulario() && mensaje()) {
        <div class="alert-ok" role="status">{{ mensaje() }}</div>
      }
      @if (!mostrarFormulario() && errorLista()) {
        <div class="alert-error" role="alert">{{ errorLista() }}</div>
      }

      @if (mostrarFormulario()) {
        <form class="formulario" [formGroup]="formulario" (ngSubmit)="guardar()">
          <h3 class="titulo-form">{{ editando() ? 'Editar usuario' : 'Nuevo usuario' }}</h3>
          @if (error()) {
            <div class="alert-error">{{ error() }}</div>
          }

          <div class="campo">
            <label class="label" for="rolId">Rol</label>
            <select class="input" id="rolId" formControlName="rolId">
              <option [ngValue]="null">Seleccionar rol</option>
              @for (rol of roles(); track rol.id) {
                <option [ngValue]="rol.id">{{ rol.nombre }}</option>
              }
            </select>
            @if (formulario.controls.rolId.touched && formulario.controls.rolId.errors?.['required']) {
              <div class="field-error">El rol es obligatorio</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="nombres">Nombres</label>
            <input class="input" id="nombres" type="text" formControlName="nombres" />
            @if (formulario.controls.nombres.touched && formulario.controls.nombres.errors?.['required']) {
              <div class="field-error">Los nombres son obligatorios</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="apellidos">Apellidos</label>
            <input class="input" id="apellidos" type="text" formControlName="apellidos" />
            @if (formulario.controls.apellidos.touched && formulario.controls.apellidos.errors?.['required']) {
              <div class="field-error">Los apellidos son obligatorios</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="email">Correo</label>
            <input class="input" id="email" type="email" formControlName="email" />
            @if (formulario.controls.email.touched && formulario.controls.email.errors?.['required']) {
              <div class="field-error">El correo es obligatorio</div>
            }
            @if (formulario.controls.email.touched && formulario.controls.email.errors?.['email']) {
              <div class="field-error">El correo no es válido</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="password">{{ editando() ? 'Nueva contraseña' : 'Contraseña' }}</label>
            <input class="input" id="password" type="password" formControlName="password" autocomplete="new-password" />
            @if (editando()) {
              <span class="ayuda">Déjala vacía para conservar la actual.</span>
            }
            @if (formulario.controls.password.touched && formulario.controls.password.errors?.['required']) {
              <div class="field-error">La contraseña es obligatoria</div>
            }
            @if (formulario.controls.password.touched && formulario.controls.password.errors?.['minlength']) {
              <div class="field-error">Mínimo 8 caracteres</div>
            }
            @if (formulario.controls.password.touched && formulario.controls.password.errors?.['pattern']) {
              <div class="field-error">Debe combinar letras y números</div>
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
              {{ guardando() ? 'Guardando…' : editando() ? 'Guardar cambios' : 'Crear usuario' }}
            </button>
          </div>
        </form>
      }

      <div class="filtros">
        <div class="campo">
          <label class="label" for="filtroRol">Filtrar por rol</label>
          <select class="input" id="filtroRol" [value]="filtroRol()" (change)="filtrarPorRol($event)">
            <option value="">Todos los roles</option>
            @for (rol of roles(); track rol.id) {
              <option [value]="rol.id">{{ rol.nombre }}</option>
            }
          </select>
        </div>
        <div class="campo">
          <label class="label" for="buscar">Buscar</label>
          <input class="input" id="buscar" type="search" placeholder="Nombre o correo"
                 [value]="busqueda()" (input)="buscar($event)" />
        </div>
        <span class="ayuda">{{ usuariosFiltrados().length }} de {{ usuarios().length }} usuarios</span>
      </div>

      @if (cargando()) {
        <p class="texto-secundario">Cargando usuarios…</p>
      } @else if (usuariosFiltrados().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">group</span>
          <p>{{ usuarios().length === 0 ? 'No hay usuarios registrados.' : 'Ningún usuario coincide con el filtro.' }}</p>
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
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (usuario of usuariosFiltrados(); track usuario.id) {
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
                  <td class="acciones-fila">
                    <button type="button" class="btn btn-secondary btn-sm editar" (click)="editar(usuario)">
                      Editar
                    </button>
                    <button type="button" class="btn btn-secondary btn-sm estado"
                            [disabled]="usuario.activo && esUsuarioActual(usuario)"
                            [title]="usuario.activo && esUsuarioActual(usuario) ? 'No puedes desactivar tu propia cuenta' : ''"
                            (click)="cambiarEstado(usuario)">
                      {{ usuario.activo ? 'Desactivar' : 'Activar' }}
                    </button>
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

      .titulo-form {
        grid-column: 1 / -1;
        margin: 0;
        font-size: 15px;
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

      .filtros {
        display: flex;
        flex-wrap: wrap;
        gap: 12px;
        align-items: flex-end;
        margin-bottom: 16px;
      }

      .filtros .campo {
        display: flex;
        flex-direction: column;
        gap: 4px;
        min-width: 200px;
      }

      .acciones-fila {
        display: flex;
        gap: 6px;
        white-space: nowrap;
      }

      .btn-sm {
        padding: 4px 10px;
        font-size: 13px;
      }

      .ayuda {
        font-size: 12px;
        color: var(--color-texto-secundario);
      }
    `,
  ],
})
export class UsuarioListComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);

  readonly usuarios = signal<Usuario[]>([]);
  readonly roles = signal<Rol[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly editando = signal<Usuario | null>(null);
  readonly error = signal<string | null>(null);
  readonly errorLista = signal<string | null>(null);
  readonly mensaje = signal<string | null>(null);

  /** HU02: filtros de la lista. */
  readonly filtroRol = signal('');
  readonly busqueda = signal('');

  readonly usuariosFiltrados = computed(() => {
    const rol = this.filtroRol();
    const texto = this.busqueda().trim().toLowerCase();
    return this.usuarios().filter(
      (u) =>
        (!rol || String(u.rolId) === rol) &&
        (!texto || `${u.nombres} ${u.apellidos} ${u.email}`.toLowerCase().includes(texto)),
    );
  });

  readonly formulario = this.fb.nonNullable.group({
    rolId: [null as number | null, [Validators.required]],
    nombres: ['', [Validators.required]],
    apellidos: ['', [Validators.required]],
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required, Validators.minLength(8), Validators.pattern(PATRON_CLAVE)]],
    nroLicencia: [''],
    activo: [true],
  });

  constructor() {
    this.cargarUsuarios();
    this.api.getRoles().subscribe({
      next: (roles) => this.roles.set(roles),
      error: () => this.errorLista.set('No se pudieron cargar los roles.'),
    });
  }

  cargarUsuarios(): void {
    this.cargando.set(true);
    this.api.getUsuarios().subscribe({
      next: (usuarios) => {
        this.usuarios.set(usuarios);
        this.cargando.set(false);
      },
      error: () => {
        this.errorLista.set('No se pudieron cargar los usuarios.');
        this.cargando.set(false);
      },
    });
  }

  filtrarPorRol(evento: Event): void {
    this.filtroRol.set((evento.target as HTMLSelectElement).value);
  }

  buscar(evento: Event): void {
    this.busqueda.set((evento.target as HTMLInputElement).value);
  }

  esUsuarioActual(usuario: Usuario): boolean {
    return this.auth.usuario()?.id === usuario.id;
  }

  alternarFormulario(): void {
    if (this.mostrarFormulario()) {
      this.cerrarFormulario();
      return;
    }
    this.editando.set(null);
    this.configurarClave(true);
    this.formulario.reset({ rolId: null, activo: true });
    this.error.set(null);
    this.mensaje.set(null);
    this.mostrarFormulario.set(true);
  }

  editar(usuario: Usuario): void {
    this.editando.set(usuario);
    this.configurarClave(false);
    this.formulario.reset({
      rolId: usuario.rolId,
      nombres: usuario.nombres,
      apellidos: usuario.apellidos,
      email: usuario.email,
      password: '',
      nroLicencia: usuario.nroLicencia ?? '',
      activo: usuario.activo,
    });
    this.error.set(null);
    this.mensaje.set(null);
    this.mostrarFormulario.set(true);
  }

  guardar(): void {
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
      password: valores.password || null,
      nroLicencia: valores.nroLicencia.trim() || null,
      activo: valores.activo,
    };
    const edicion = this.editando();
    const peticion = edicion ? this.api.updateUsuario(edicion.id, body) : this.api.createUsuario(body);

    this.guardando.set(true);
    this.error.set(null);
    peticion.subscribe({
      next: () => {
        this.guardando.set(false);
        this.cerrarFormulario();
        this.mensaje.set(edicion ? 'Usuario actualizado correctamente.' : 'Usuario creado correctamente.');
        this.cargarUsuarios();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.error.set(this.mensajeError(err, edicion ? 'No se pudo actualizar el usuario.' : 'No se pudo crear el usuario.'));
      },
    });
  }

  cambiarEstado(usuario: Usuario): void {
    this.mensaje.set(null);
    this.errorLista.set(null);
    this.api.cambiarEstadoUsuario(usuario.id, !usuario.activo).subscribe({
      next: (actualizado) => {
        this.usuarios.update((lista) => lista.map((u) => (u.id === actualizado.id ? actualizado : u)));
        this.mensaje.set(
          `${actualizado.nombres} ${actualizado.apellidos} quedó ${actualizado.activo ? 'activo' : 'inactivo'}.`,
        );
      },
      error: (err: unknown) => this.errorLista.set(this.mensajeError(err, 'No se pudo cambiar el estado del usuario.')),
    });
  }

  private cerrarFormulario(): void {
    this.mostrarFormulario.set(false);
    this.editando.set(null);
    this.error.set(null);
  }

  /** Al crear, la contraseña es obligatoria; al editar, es opcional. */
  private configurarClave(obligatoria: boolean): void {
    const control = this.formulario.controls.password;
    control.setValidators(
      obligatoria
        ? [Validators.required, Validators.minLength(8), Validators.pattern(PATRON_CLAVE)]
        : [Validators.minLength(8), Validators.pattern(PATRON_CLAVE)],
    );
    control.updateValueAndValidity();
  }

  private mensajeError(err: unknown, porDefecto: string): string {
    if (err instanceof HttpErrorResponse && err.error?.mensaje) {
      return err.error.mensaje;
    }
    if (err instanceof HttpErrorResponse && err.status === 400) {
      return 'Datos inválidos. Verifica el correo y la contraseña.';
    }
    return porDefecto;
  }
}
