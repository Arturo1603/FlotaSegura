import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { PlanMantenimiento, PlanMantenimientoRequest } from '../../core/models';
import { km } from '../../core/format';

@Component({
  selector: 'app-plan-list',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Planes de mantenimiento</h2>
        <button type="button" class="btn btn-secondary" (click)="alternarFormulario()">
          <span class="material-symbols-outlined">{{ mostrarFormulario() ? 'close' : 'add' }}</span>
          {{ mostrarFormulario() ? 'Cancelar' : 'Nuevo plan' }}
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
            <label class="label" for="tipoVehiculo">Tipo de vehículo</label>
            <input class="input" id="tipoVehiculo" type="text" formControlName="tipoVehiculo" placeholder="Opcional" />
          </div>

          <div class="campo">
            <label class="label" for="intervaloKm">Intervalo (km)</label>
            <input class="input" id="intervaloKm" type="number" min="0" formControlName="intervaloKm" />
          </div>

          <div class="campo">
            <label class="label" for="intervaloDias">Intervalo (días)</label>
            <input class="input" id="intervaloDias" type="number" min="0" formControlName="intervaloDias" />
          </div>

          <div class="campo">
            <label class="label" for="toleranciaKm">Tolerancia (km)</label>
            <input class="input" id="toleranciaKm" type="number" min="0" formControlName="toleranciaKm" />
          </div>

          <div class="campo campo-check">
            <label class="check">
              <input type="checkbox" formControlName="activo" />
              <span>Activo</span>
            </label>
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">
              {{ guardando() ? 'Guardando…' : 'Crear plan' }}
            </button>
          </div>
        </form>
      }

      @if (cargando()) {
        <p class="texto-secundario">Cargando planes…</p>
      } @else if (errorLista()) {
        <div class="alert-error">{{ errorLista() }}</div>
      } @else if (planes().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">build</span>
          <p>No hay planes registrados.</p>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Nombre</th>
                <th>Tipo</th>
                <th>Intervalo</th>
                <th>Tolerancia</th>
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (plan of planes(); track plan.id) {
                <tr>
                  <td>{{ plan.nombre }}</td>
                  <td>{{ plan.tipoVehiculo || 'Todos' }}</td>
                  <td>
                    {{ plan.intervaloKm !== null ? km(plan.intervaloKm) : '—' }}
                    @if (plan.intervaloDias !== null) {
                      · {{ plan.intervaloDias }} días
                    }
                  </td>
                  <td>{{ plan.toleranciaKm !== null ? km(plan.toleranciaKm) : '—' }}</td>
                  <td>
                    @if (plan.activo) {
                      <span class="badge badge-green">Activo</span>
                    } @else {
                      <span class="badge badge-gray">Inactivo</span>
                    }
                  </td>
                  <td>
                    <button
                      type="button"
                      class="btn btn-secondary btn-sm"
                      (click)="alternarEstado(plan)"
                    >
                      {{ plan.activo ? 'Desactivar' : 'Activar' }}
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

      .btn-sm {
        padding: 4px 10px;
        font-size: 12px;
      }
    `,
  ],
})
export class PlanListComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly planes = signal<PlanMantenimiento[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly errorLista = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly km = km;

  readonly formulario = this.fb.nonNullable.group({
    nombre: ['', [Validators.required, Validators.maxLength(80)]],
    tipoVehiculo: ['', [Validators.maxLength(20)]],
    intervaloKm: [null as number | null, [Validators.min(0)]],
    intervaloDias: [null as number | null, [Validators.min(0)]],
    toleranciaKm: [null as number | null, [Validators.min(0)]],
    activo: [true],
  });

  constructor() {
    this.cargarPlanes();
  }

  cargarPlanes(): void {
    this.cargando.set(true);
    this.errorLista.set(null);
    this.api.getPlanes().subscribe({
      next: (planes) => {
        this.planes.set(planes);
        this.cargando.set(false);
      },
      error: (err: unknown) => {
        console.error('Error al cargar planes', err);
        this.errorLista.set(this.extraerMensaje(err, 'No se pudieron cargar los planes.'));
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
    const intervaloKm = this.numero(valores.intervaloKm);
    const intervaloDias = this.numero(valores.intervaloDias);

    if ((intervaloKm !== null && intervaloKm <= 0) || (intervaloDias !== null && intervaloDias <= 0)) {
      this.error.set('Los intervalos de kilómetros y días deben ser mayores a cero.');
      return;
    }
    if (intervaloKm === null && intervaloDias === null) {
      this.error.set('Debe especificar al menos un intervalo mayor a cero (kilómetros o días).');
      return;
    }

    const body: PlanMantenimientoRequest = {
      nombre: valores.nombre.trim(),
      tipoVehiculo: valores.tipoVehiculo.trim() || null,
      intervaloKm,
      intervaloDias,
      toleranciaKm: this.numero(valores.toleranciaKm) ?? 0,
      activo: valores.activo,
    };

    this.guardando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.api.createPlan(body).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set('Plan creado correctamente.');
        this.formulario.reset({ activo: true });
        this.cargarPlanes();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        const fallback =
          err instanceof HttpErrorResponse && err.status === 400
            ? 'Datos inválidos. Revisa los intervalos del plan.'
            : 'No se pudo crear el plan. Inténtalo de nuevo.';
        this.error.set(this.extraerMensaje(err, fallback));
        console.error('Error al crear plan', err);
      },
    });
  }

  alternarEstado(plan: PlanMantenimiento): void {
    this.errorLista.set(null);
    this.api.cambiarEstadoPlan(plan.id, !plan.activo).subscribe({
      next: () => {
        this.cargarPlanes();
      },
      error: (err: unknown) => {
        console.error('Error al cambiar estado del plan', err);
        this.errorLista.set(this.extraerMensaje(err, 'No se pudo actualizar el estado del plan.'));
      },
    });
  }

  private numero(valor: number | null): number | null {
    return valor === null || Number.isNaN(valor) ? null : Number(valor);
  }

  private extraerMensaje(err: unknown, fallback: string): string {
    if (err instanceof HttpErrorResponse && err.error && typeof err.error === 'object' && 'mensaje' in err.error) {
      const mensaje = (err.error as { mensaje?: unknown }).mensaje;
      if (typeof mensaje === 'string' && mensaje.trim().length > 0) {
        return mensaje;
      }
    }
    return fallback;
  }
}
