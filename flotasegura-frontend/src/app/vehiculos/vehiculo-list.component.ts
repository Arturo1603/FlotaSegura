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
        <a class="btn btn-primary" routerLink="/vehiculos/nuevo" aria-label="Nuevo vehículo">
          <span class="material-symbols-outlined">add</span>
          Nuevo vehículo
        </a>
      </div>

      @if (!cargando() && !error()) {
        <div class="indicadores">
          <div class="kpi">
            <span class="kpi-label">Total de vehículos</span>
            <span class="kpi-value">{{ totalVehiculos() }}</span>
          </div>

          <div class="kpi">
            <span class="kpi-label">Activos</span>
            <span class="kpi-value">{{ totalActivos() }}</span>
          </div>

          <div class="kpi">
            <span class="kpi-label">En taller</span>
            <span class="kpi-value">{{ totalEnTaller() }}</span>
          </div>

          <div class="kpi">
            <span class="kpi-label">Bloqueados</span>
            <span class="kpi-value">
              {{ vehiculosBloqueados().length }}
            </span>
          </div>

          <div class="kpi">
            <span class="kpi-label">Inactivos</span>
            <span class="kpi-value">{{ totalInactivos() }}</span>
          </div>
        </div>

        <div class="filtros">
          <div class="campo">
            <label class="label" for="filtroTipo">Tipo de vehículo</label>

            <select
              #tipoFiltro
              id="filtroTipo"
              class="input"
              [value]="filtroTipo()"
              (change)="filtroTipo.set(tipoFiltro.value)"
            >
              <option value="">Todos los tipos</option>

              @for (tipo of tiposVehiculo(); track tipo) {
                <option [value]="tipo">{{ tipo }}</option>
              }
            </select>
          </div>

          <div class="campo">
            <label class="label" for="filtroEstado">Estado</label>

            <select
              #estadoFiltro
              id="filtroEstado"
              class="input"
              [value]="filtroEstado()"
              (change)="filtroEstado.set(estadoFiltro.value)"
            >
              <option value="">Todos los estados</option>

              @for (estado of estadosVehiculo; track estado.valor) {
                <option [value]="estado.valor">
                  {{ estado.nombre }}
                </option>
              }
            </select>
          </div>

          <button type="button" class="btn btn-secondary" (click)="limpiarFiltros()">
            Limpiar filtros
          </button>
        </div>
      }

      @if (vehiculosBloqueados().length > 0) {
        <div class="alert-error" style="margin-bottom: 16px;">
          Hay {{ vehiculosBloqueados().length }} vehículo(s) bloqueado(s) por mantenimiento vencido.
          No pueden asignarse a ruta ni registrar salida hasta regularizar su mantenimiento.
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
          <a class="btn btn-primary" routerLink="/vehiculos/nuevo" aria-label="Nuevo vehículo"
            >Nuevo vehículo</a
          >
        </div>
      } @else if (vehiculosFiltrados().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">search_off</span>
          <p>No se encontraron vehículos con los filtros seleccionados.</p>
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
              @for (v of vehiculosFiltrados(); track v.id) {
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
                        <span class="badge badge-gray">{{
                          v.estado === 'INACTIVO' ? 'Inactivo' : v.estado
                        }}</span>
                      }
                    }
                  </td>
                  <td>
                    <div class="acciones-vehiculo">
                      <button
                        type="button"
                        class="btn btn-secondary btn-sm"
                        [disabled]="v.estado !== 'ACTIVO' || procesandoId() === v.id"
                        [title]="
                          v.estado === 'BLOQUEADO'
                            ? 'Bloqueado por mantenimiento vencido'
                            : 'Registrar salida'
                        "
                        (click)="registrarSalida(v)"
                      >
                        {{ procesandoId() === v.id ? 'Registrando…' : 'Registrar salida' }}
                      </button>

                      <a
                        class="btn btn-secondary btn-sm"
                        [routerLink]="['/vehiculos', v.id, 'editar']"
                      >
                        <span class="material-symbols-outlined">edit</span>
                        Editar
                      </a>
                    </div>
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
      .indicadores {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(140px, 1fr));
        gap: 12px;
        margin-bottom: 20px;
      }

      .filtros {
        display: flex;
        flex-wrap: wrap;
        gap: 12px;
        align-items: flex-end;
        margin-bottom: 20px;
      }

      .filtros .campo {
        flex: 1;
        min-width: 180px;
      }
      .acciones-vehiculo {
        display: flex;
        align-items: center;
        gap: 8px;
        white-space: nowrap;
      }

      .acciones-vehiculo .btn {
        display: inline-flex;
        align-items: center;
        justify-content: center;
        height: 36px;
        box-sizing: border-box;
      }

      .acciones-vehiculo a,
      .acciones-vehiculo a:hover {
        text-decoration: none;
      }

      .acciones-vehiculo .material-symbols-outlined {
        font-size: 18px;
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

  readonly filtroTipo = signal('');
  readonly filtroEstado = signal('');

  readonly tiposVehiculo = computed(() => [...new Set(this.vehiculos().map((v) => v.tipo))].sort());

  readonly estadosVehiculo = [
    { valor: 'ACTIVO', nombre: 'Activo' },
    { valor: 'EN_TALLER', nombre: 'En taller' },
    { valor: 'BLOQUEADO', nombre: 'Bloqueado' },
    { valor: 'INACTIVO', nombre: 'Inactivo' },
  ];

  readonly vehiculosFiltrados = computed(() =>
    this.vehiculos().filter(
      (v) =>
        (!this.filtroTipo() || v.tipo === this.filtroTipo()) &&
        (!this.filtroEstado() || v.estado === this.filtroEstado()),
    ),
  );

  readonly totalVehiculos = computed(() => this.vehiculos().length);

  readonly totalActivos = computed(
    () => this.vehiculos().filter((v) => v.estado === 'ACTIVO').length,
  );

  readonly totalEnTaller = computed(
    () => this.vehiculos().filter((v) => v.estado === 'EN_TALLER').length,
  );

  readonly totalInactivos = computed(
    () => this.vehiculos().filter((v) => v.estado === 'INACTIVO').length,
  );

  constructor() {
    this.cargar();
  }

  limpiarFiltros(): void {
    this.filtroTipo.set('');
    this.filtroEstado.set('');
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
