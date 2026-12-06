import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Vehiculo } from '../core/models';
import { currency, km } from '../core/format';

@Component({
  selector: 'app-vehiculo-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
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
      } @else if (vehiculos().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay vehículos registrados.</p>
        <a
          class="btn btn-primary"
          routerLink="/vehiculos/nuevo"
          aria-label="Nuevo vehículo"
        >Nuevo vehículo</a>
      } @else {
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
            </tr>
          </thead>
          <tbody>
            @for (v of vehiculos(); track v.id) {
            <tr>
              <td>{{ v.placa }}</td>
              <td>{{ v.marca }}</td>
              <td>{{ v.modelo }}</td>
              <td>{{ v.anio }}</td>
              <td>{{ v.tipo }}</td>
              <td>{{ km(v.kmActual) }}</td>
              <td>{{ v.conductorNombre }}</td>
            </tr>
            }
          </tbody>
        </table>
      }
    </section>
  `,
  styles: [
    `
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
  km = km;
  cargando = signal(true);

  vehiculos = signal<Vehiculo[]>([]);

  constructor() {
    this.apiService.get<Vehiculo[]>('/vehiculos').subscribe({
      next: (vehiculos: Vehiculo[]) => {
        this.vehiculos.set(vehiculos);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar vehículos', err);
        this.cargando.set(false);
      },
    });
  }
}