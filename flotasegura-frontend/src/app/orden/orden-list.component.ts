import { Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { OrdenTrabajo } from '../core/models';

@Component({
  selector: 'app-orden-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
        <h2 class="card-title">Órdenes de trabajo</h2>
      </div>

      @if (ordenes().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay órdenes registradas.</p>
      } @else {
        <table class="table">
          <thead>
            <tr>
              <th>Código</th>
              <th>Tipo</th>
              <th>Estado</th>
              <th>Km Ingreso</th>
              <th>Costo Mano de Obra</th>
              <th>Costo Total</th>
            </tr>
          </thead>
          <tbody>
            @for (o of ordenes(); track o.id) {
            <tr>
              <td>{{ o.codigo }}</td>
              <td>{{ o.tipo }}</td>
              <td>{{ o.estado }}</td>
              <td>{{ o.kmIngreso }}</td>
              <td>{{ o.costoManoObra }}</td>
              <td>{{ o.costoTotal }}</td>
            </tr>
            }
          </tbody>
        </table>
      }
    </section>
  `,
  styles: [],
})
export class OrdenListComponent {
  private readonly apiService = inject(ApiService);

  ordenes = signal<OrdenTrabajo[]>([]);

  constructor() {
    this.apiService.ordenes().subscribe({
      next: (ordenes: OrdenTrabajo[]) => {
        this.ordenes.set(ordenes);
      },
      error: (err) => {
        console.error('Error al cargar órdenes', err);
      },
    });
  }
}