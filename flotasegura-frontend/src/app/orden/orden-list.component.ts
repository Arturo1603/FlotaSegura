import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { OrdenTrabajo, Vehiculo } from '../core/models';
import { currency, km } from '../core/format';

@Component({
  selector: 'app-orden-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Órdenes de trabajo</h2>
        <a
          class="btn btn-primary"
          routerLink="/ordenes/nuevo"
          aria-label="Nueva orden"
        >Nueva orden</a>
      </div>

      <div class="filtro">
        <label class="label" for="vehiculoId">Historial por vehículo</label>
        <select
          class="input"
          id="vehiculoId"
          [value]="vehiculoId() ?? ''"
          (change)="filtrarPorVehiculo($event)"
        >
          <option value="">Todos</option>
          @for (v of vehiculos(); track v.id) {
            <option [value]="v.id">{{ v.placa }} - {{ v.marca }} {{ v.modelo }}</option>
          }
        </select>
      </div>

      @if (cargando()) {
        <div class="skeleton-table">
          @for (i of [1, 2, 3]; track i) {
          <div class="skeleton-row">
            <div class="skeleton-cell"></div>
            <div class="skeleton-cell"></div>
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
      } @else if (ordenes().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">assignment</span>
          <p>No hay órdenes registradas.</p>
          <a class="btn btn-primary" routerLink="/ordenes/nuevo">Nueva orden</a>
        </div>
      } @else {
        <table class="table">
          <thead>
            <tr>
              <th>Código</th>
              <th>Vehículo</th>
              <th>Tipo</th>
              <th>Estado</th>
              <th>Km ingreso</th>
              <th>Costo total</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (o of ordenes(); track o.id) {
            <tr>
              <td>{{ o.codigo }}</td>
              <td>{{ o.vehiculoPlaca }}</td>
              <td>{{ o.tipo }}</td>
              <td><span [class]="estadoClase(o.estado)">{{ o.estado }}</span></td>
              <td>{{ km(o.kmIngreso) }}</td>
              <td>{{ currency(o.costoTotal) }}</td>
              <td>
                <a class="table-actions" [routerLink]="['/ordenes', o.id]">Ver</a>
              </td>
            </tr>
            }
          </tbody>
        </table>
      }
    </section>
  `,
  styles: [
    `
      .cabecera {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 12px;
        margin-bottom: 16px;
        flex-wrap: wrap;
      }

      .filtro {
        display: grid;
        gap: 6px;
        max-width: 320px;
        margin-bottom: 16px;
      }

      .filtro .label {
        margin-bottom: 0;
      }

      .skeleton-table {
        width: 100%;
      }

      .skeleton-row {
        display: flex;
        gap: 8px;
        padding: 8px 0;
        border-bottom: 1px solid var(--color-borde);
      }

      .skeleton-cell {
        flex: 1;
        height: 14px;
        background: var(--color-fondo);
        border-radius: 3px;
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
export class OrdenListComponent {
  private readonly api = inject(ApiService);

  km = km;
  currency = currency;

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly ordenes = signal<OrdenTrabajo[]>([]);
  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly vehiculoId = signal<number | null>(null);

  constructor() {
    this.cargarVehiculos();
    this.cargarOrdenes();
  }

  cargarVehiculos(): void {
    this.api.get<Vehiculo[]>('/vehiculos').subscribe({
      next: (vehiculos) => this.vehiculos.set(vehiculos),
      error: (err) => console.error('Error al cargar vehículos', err),
    });
  }

  cargarOrdenes(): void {
    const vehiculoId = this.vehiculoId();
    this.cargando.set(true);
    this.error.set(null);
    this.api
      .get<OrdenTrabajo[]>('/ordenes', vehiculoId ? { vehiculoId } : undefined)
      .subscribe({
        next: (ordenes) => {
          this.ordenes.set(ordenes);
          this.cargando.set(false);
        },
        error: (err) => {
          console.error('Error al cargar órdenes', err);
          this.error.set('No se pudieron cargar las órdenes de trabajo.');
          this.cargando.set(false);
        },
      });
  }

  filtrarPorVehiculo(event: Event): void {
    const valor = (event.target as HTMLSelectElement).value;
    const id = Number(valor);
    this.vehiculoId.set(valor !== '' && !Number.isNaN(id) && id > 0 ? id : null);
    this.cargarOrdenes();
  }

  estadoClase(estado: string): string {
    switch (estado) {
      case 'ABIERTA':
        return 'badge badge-blue';
      case 'EN_PROCESO':
        return 'badge badge-amber';
      case 'CERRADA':
        return 'badge badge-green';
      case 'ANULADA':
        return 'badge badge-red';
      default:
        return 'badge badge-gray';
    }
  }
}
