import { Component, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import {
  PlanMantenimiento,
  ProgramacionMantenimiento,
  ProgramacionMantenimientoRequest,
  Vehiculo,
} from '../../core/models';
import { date, km } from '../../core/format';

@Component({
  selector: 'app-programacion-list',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Programaciones de mantenimiento</h2>
        <button type="button" class="btn btn-secondary" (click)="alternarFormulario()">
          <span class="material-symbols-outlined">{{ mostrarFormulario() ? 'close' : 'add' }}</span>
          {{ mostrarFormulario() ? 'Cancelar' : 'Nueva programación' }}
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
            <label class="label" for="vehiculoId">Vehículo</label>
            <select class="input" id="vehiculoId" formControlName="vehiculoId">
              <option [ngValue]="null">Seleccionar vehículo</option>
              @for (vehiculo of vehiculos(); track vehiculo.id) {
                <option [ngValue]="vehiculo.id">{{ vehiculo.placa }} - {{ vehiculo.marca }} {{ vehiculo.modelo }}</option>
              }
            </select>
            @if (formulario.get('vehiculoId')?.touched && formulario.get('vehiculoId')?.errors?.['required']) {
              <div class="field-error">El vehículo es obligatorio</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="planId">Plan</label>
            <select class="input" id="planId" formControlName="planId">
              <option [ngValue]="null">Seleccionar plan</option>
              @for (plan of planes(); track plan.id) {
                <option [ngValue]="plan.id">{{ plan.nombre }}</option>
              }
            </select>
            @if (formulario.get('planId')?.touched && formulario.get('planId')?.errors?.['required']) {
              <div class="field-error">El plan es obligatorio</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="ultimoKm">Último km</label>
            <input class="input" id="ultimoKm" type="number" min="0" formControlName="ultimoKm" />
          </div>

          <div class="campo">
            <label class="label" for="ultimaFecha">Última fecha</label>
            <input class="input" id="ultimaFecha" type="date" formControlName="ultimaFecha" />
          </div>

          <div class="campo">
            <label class="label" for="proximoKm">Próximo km</label>
            <input class="input" id="proximoKm" type="number" min="0" formControlName="proximoKm" />
          </div>

          <div class="campo">
            <label class="label" for="proximaFecha">Próxima fecha</label>
            <input class="input" id="proximaFecha" type="date" formControlName="proximaFecha" />
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">
              {{ guardando() ? 'Guardando…' : 'Crear programación' }}
            </button>
          </div>
        </form>
      }

      @if (cargando()) {
        <p class="texto-secundario">Cargando programaciones…</p>
      } @else if (errorLista()) {
        <div class="alert-error">{{ errorLista() }}</div>
      } @else if (programaciones().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">event_note</span>
          <p>No hay programaciones registradas.</p>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Vehículo</th>
                <th>Plan</th>
                <th>Próximo km</th>
                <th>Próxima fecha</th>
                <th>Estado</th>
              </tr>
            </thead>
            <tbody>
              @for (programacion of programaciones(); track programacion.id) {
                <tr>
                  <td>
                    {{ programacion.vehiculoPlaca }}
                    @if (vehiculosBloqueadosIds().has(programacion.vehiculoId)) {
                      <span class="badge badge-red" style="margin-left: 6px;">Vehículo bloqueado</span>
                    }
                  </td>
                  <td>{{ programacion.planNombre }}</td>
                  <td>{{ programacion.proximoKm !== null ? km(programacion.proximoKm) : '—' }}</td>
                  <td>{{ date(programacion.proximaFecha) }}</td>
                  <td>
                    @switch (programacion.estado) {
                      @case ('PENDIENTE') {
                        <span class="badge badge-green">Al día</span>
                      }
                      @case ('PROXIMO') {
                        <span class="badge badge-amber">Próximo</span>
                      }
                      @case ('VENCIDO') {
                        <span class="badge badge-red">Vencido</span>
                      }
                      @default {
                        <span class="badge badge-gray">{{ programacion.estado }}</span>
                      }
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
export class ProgramacionListComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly programaciones = signal<ProgramacionMantenimiento[]>([]);
  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly planes = signal<PlanMantenimiento[]>([]);
  readonly vehiculosBloqueadosIds = computed(
    () => new Set(this.vehiculos().filter((v) => v.estado === 'BLOQUEADO').map((v) => v.id)),
  );
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly mostrarFormulario = signal(false);
  readonly errorLista = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly date = date;
  readonly km = km;

  readonly formulario = this.fb.nonNullable.group({
    vehiculoId: [null as number | null, [Validators.required]],
    planId: [null as number | null, [Validators.required]],
    ultimoKm: [null as number | null],
    ultimaFecha: [''],
    proximoKm: [null as number | null],
    proximaFecha: [''],
    estado: ['PENDIENTE', [Validators.required]],
  });

  constructor() {
    this.cargarProgramaciones();
    this.api.getVehiculosFiltrados().subscribe({
      next: (vehiculos) => this.vehiculos.set(vehiculos),
      error: (err) => console.error('Error al cargar vehículos', err),
    });
    this.api.getPlanes().subscribe({
      next: (planes) => this.planes.set(planes),
      error: (err) => console.error('Error al cargar planes', err),
    });
  }

  cargarProgramaciones(): void {
    this.cargando.set(true);
    this.errorLista.set(null);
    this.api.getProgramaciones().subscribe({
      next: (programaciones) => {
        this.programaciones.set(programaciones);
        this.cargando.set(false);
      },
      error: (err: unknown) => {
        console.error('Error al cargar programaciones', err);
        this.errorLista.set(this.extraerMensaje(err, 'No se pudieron cargar las programaciones.'));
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
    const body: ProgramacionMantenimientoRequest = {
      vehiculoId: valores.vehiculoId!,
      planId: valores.planId!,
      ultimoKm: this.numero(valores.ultimoKm),
      ultimaFecha: valores.ultimaFecha || null,
      proximoKm: this.numero(valores.proximoKm),
      proximaFecha: valores.proximaFecha || null,
      estado: valores.estado,
    };

    this.guardando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.api.createProgramacion(body).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set('Programación creada correctamente.');
        this.formulario.reset({ estado: 'PENDIENTE' });
        this.cargarProgramaciones();
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        const fallback =
          err instanceof HttpErrorResponse && err.status === 400
            ? 'Datos inválidos. Revisa el vehículo, el plan y las fechas.'
            : 'No se pudo crear la programación. Inténtalo de nuevo.';
        this.error.set(this.extraerMensaje(err, fallback));
        console.error('Error al crear programación', err);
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
