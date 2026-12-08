import { Component, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Alerta, Vehiculo } from '../core/models';
import { km } from '../core/format';

@Component({
  selector: 'app-vehiculo-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Vehículos</h2>
        <a
          class="btn btn-primary"
          routerLink="/vehiculos/nuevo"
          aria-label="Nuevo vehículo"
        >
          <span class="material-symbols-outlined">add</span>
          Nuevo vehículo
        </a>
      </div>

      @if (vehiculosBloqueados().length > 0) {
        <div class="alert-error" style="margin-bottom: 16px;">
          Hay {{ vehiculosBloqueados().length }} vehículo(s) bloqueado(s) por mantenimiento vencido. No pueden asignarse a ruta ni registrar salida hasta regularizar su mantenimiento.
        </div>
      }

      @if (accionError()) {
        <div class="alert-error" style="margin-bottom: 16px;">{{ accionError() }}</div>
      }
      @if (accionOk()) {
        <div class="alert-ok" style="margin-bottom: 16px;">{{ accionOk() }}</div>
      }

      @if (cargando()) {
        <div class="skeleton-table">
          @for (i of [1, 2, 3]; track i) {
            <div class="skeleton-row">
              <div class="skeleton-cell"></div>
              <div class="skeleton-cell"></div>
              <div class="skeleton-cell"></div>
              <div class="skeleton-cell"></div>
              <div class="skeleton-cell"></div>
            </div>
          }
        </div>
      } @else if (error()) {
        <div class="alert-error">{{ error() }}</div>
      } @else if (vehiculos().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">directions_car</span>
          <p>No hay vehículos registrados.</p>
          <a
            class="btn btn-primary"
            routerLink="/vehiculos/nuevo"
            aria-label="Nuevo vehículo"
          >Nuevo vehículo</a>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Placa</th>
                <th>Marca</th>
                <th>Modelo</th>
                <th>Año</th>
                <th>Tipo</th>
                <th>Km Actual</th>
                <th>Conductor</th>
                <th>Estado</th>
                <th>Acciones</th>
              </tr>
            </thead>
            <tbody>
              @for (v of vehiculos(); track v.id) {
                <tr>
                  <td>{{ v.placa }}</td>
                  <td>{{ v.marca }}</td>
                  <td>{{ v.modelo }}</td>
                  <td>{{ v.anio ?? '—' }}</td>
                  <td>{{ v.tipo }}</td>
                  <td>{{ km(v.kmActual) }}</td>
                  <td>{{ v.conductorNombre || 'Sin asignar' }}</td>
                  <td>
                    @switch (v.estado) {
                      @case ('ACTIVO') {
                        <span class="badge badge-green">Activo</span>
                      }
                      @case ('EN_TALLER') {
                        <span class="badge badge-amber">En taller</span>
                      }
                      @case ('BLOQUEADO') {
                        <span class="badge badge-red">Bloqueado</span>
                        <div class="motivo-bloqueo">{{ motivoBloqueo(v.id) }}</div>
                      }
                      @default {
                        <span class="badge badge-gray">{{ v.estado === 'INACTIVO' ? 'Inactivo' : v.estado }}</span>
                      }
                    }
                  </td>
                  <td>
                    <button
                      type="button"
                      class="btn btn-secondary btn-sm"
                      [disabled]="v.estado !== 'ACTIVO' || procesandoId() === v.id"
                      [title]="v.estado === 'BLOQUEADO' ? 'Bloqueado por mantenimiento vencido' : 'Registrar salida'"
                      (click)="registrarSalida(v)"
                    >
                      {{ procesandoId() === v.id ? 'Registrando…' : 'Registrar salida' }}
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

      .tabla-scroll {
        overflow-x: auto;
      }

      .motivo-bloqueo {
        margin-top: 4px;
        font-size: 12px;
        color: #991b1b;
      }

      .btn-sm {
        padding: 4px 10px;
        font-size: 12px;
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

      .skeleton-table {
        width: 100%;
      }

      .skeleton-row {
        display: flex;
        gap: 12px;
        padding: 12px 0;
        border-bottom: 1px solid var(--color-borde);
      }

      .skeleton-cell {
        flex: 1;
        height: 16px;
        background: var(--color-fondo);
        border-radius: 4px;
        animation: skeleton 1.5s infinite ease-in-out;
      }

      @keyframes skeleton {
        0% {
          background-color: var(--color-fondo);
        }
        50% {
          background-color: var(--color-borde-input);
        }
        100% {
          background-color: var(--color-fondo);
        }
      }
    `,
  ],
})
export class VehiculoListComponent {
  private readonly apiService = inject(ApiService);
  readonly km = km;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly accionError = signal<string | null>(null);
  readonly accionOk = signal<string | null>(null);
  readonly procesandoId = signal<number | null>(null);
  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly alertasBloqueo = signal<Alerta[]>([]);

  readonly vehiculosBloqueados = computed(() =>
    this.vehiculos().filter((v) => v.estado === 'BLOQUEADO'),
  );

  constructor() {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.apiService.getVehiculosFiltrados().subscribe({
      next: (vehiculos) => {
        this.vehiculos.set(vehiculos);
        this.cargando.set(false);
      },
      error: (err: unknown) => {
        console.error('Error al cargar vehículos', err);
        this.error.set(this.extraerMensaje(err, 'No se pudieron cargar los vehículos.'));
        this.cargando.set(false);
      },
    });
    this.apiService.getAlertas(false).subscribe({
      next: (alertas) => {
        this.alertasBloqueo.set(alertas.filter((a) => a.tipo === 'VEHICULO_BLOQUEADO'));
      },
      error: () => {
        this.alertasBloqueo.set([]);
      },
    });
  }

  motivoBloqueo(vehiculoId: number): string {
    const alerta = this.alertasBloqueo().find((a) => a.vehiculoId === vehiculoId);
    return alerta ? alerta.mensaje : 'Mantenimiento vencido (supera tolerancia de km).';
  }

  registrarSalida(vehiculo: Vehiculo): void {
    this.accionError.set(null);
    this.accionOk.set(null);
    this.procesandoId.set(vehiculo.id);
    this.apiService.registrarSalidaVehiculo(vehiculo.id).subscribe({
      next: () => {
        this.procesandoId.set(null);
        this.accionOk.set(`Salida registrada para el vehículo ${vehiculo.placa}.`);
      },
      error: (err: unknown) => {
        this.procesandoId.set(null);
        this.accionError.set(
          this.extraerMensaje(err, 'No se pudo registrar la salida del vehículo.'),
        );
      },
    });
  }

  private extraerMensaje(err: unknown, fallback: string): string {
    if (
      err instanceof HttpErrorResponse &&
      err.error &&
      typeof err.error === 'object' &&
      'mensaje' in err.error
    ) {
      const mensaje = (err.error as { mensaje?: unknown }).mensaje;
      if (typeof mensaje === 'string' && mensaje.trim().length > 0) {
        return mensaje;
      }
    }
    return fallback;
  }
}