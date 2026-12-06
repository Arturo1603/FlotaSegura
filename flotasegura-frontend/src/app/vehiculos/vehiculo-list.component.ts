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
      </div>

      @if (vehiculos().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay vehículos registrados.</p>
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
  styles: [],
})
export class VehiculoListComponent {
  private readonly apiService = inject(ApiService);
  km = km;

  vehiculos = signal<Vehiculo[]>([]);

  constructor() {
    this.apiService.get<Vehiculo[]>('/vehiculos').subscribe({
      next: (vehiculos: Vehiculo[]) => {
        this.vehiculos.set(vehiculos);
      },
      error: (err) => {
        console.error('Error al cargar vehículos', err);
      },
    });
  }
}