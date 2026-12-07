import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { Rol, RolRequest } from '../../core/models';

@Component({
  selector: 'app-rol-list',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Roles</h2>
        <button type="button" class="btn btn-secondary" (click)="alternarFormulario()">
          <span class="material-symbols-outlined">{{ mostrarFormulario() ? 'close' : 'add' }}</span>
          {{ mostrarFormulario() ? 'Cancelar' : 'Nuevo rol' }}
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
            <label class="label" for="nombre">Nombre</label>
            <input class="input" id="nombre" type="text" formControlName="nombre" />
            @if (formulario.get('nombre')?.touched && formulario.get('nombre')?.errors?.['required']) {
              <div class="field-error">El nombre es obligatorio</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="descripcion">Descripción</label>
            <input class="input" id="descripcion" type="text" formControlName="descripcion" />
            @if (formulario.get('descripcion')?.touched && formulario.get('descripcion')?.errors?.['required']) {
              <div class="field-error">La descripción es obligatoria</div>
            }
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">
              {{ guardando() ? 'Guardando…' : 'Crear rol' }}
            </button>
          </div>
        </form>
      }

      @if (cargando()) {
        <p class="texto-secundario">Cargando roles…</p>
      } @else if (roles().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">admin_panel_settings</span>
          <p>No hay roles registrados.</p>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Nombre</th>
                <th>Descripción</th>
              </tr>
            </thead>
            <tbody>
              @for (rol of roles(); track rol.id) {
                <tr>
                  <td>{{ rol.nombre }}</td>
                  <td>{{ rol.descripcion || '—' }}</td>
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
export class RolListComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly roles = signal<Rol[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [Validators.required]],
    descripcion: ['', [Validators.required]],
  });

  constructor() {
    this.cargarRoles();
  }

  cargarRoles(): void {
    this.cargando.set(true);
    this.api.getRoles().subscribe({
      next: (roles) => {
        this.roles.set(roles);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar roles', err);
        this.error.set('No se pudieron cargar los roles.');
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
    const body: RolRequest = {
      nombre: valores.nombre.trim(),
      descripcion: valores.descripcion.trim(),
    };

    this.guardando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.api.createRol(body).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set('Rol creado correctamente.');
        this.formulario.reset();
        this.cargarRoles();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        if (err instanceof HttpErrorResponse && err.status === 400) {
          this.error.set('Datos inválidos. Verifica el nombre del rol.');
        } else {
          this.error.set('No se pudo crear el rol. Inténtalo de nuevo.');
        }
        console.error('Error al crear rol', err);
      },
    });
  }
}
