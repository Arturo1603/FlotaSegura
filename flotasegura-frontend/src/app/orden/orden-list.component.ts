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
        <a
          class="btn btn-primary"
          routerLink="/ordenes/nuevo"
          aria-label="Nueva orden"
        >Nueva orden</a>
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
      } @else if (ordenes().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay órdenes registradas.</p>
        <a class="btn btn-primary" routerLink="/ordenes/nuevo">Nueva orden</a>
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
  styles: [
    `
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
  private readonly apiService = inject(ApiService);
  cargando = signal(true);

  ordenes = signal<OrdenTrabajo[]>([]);

  constructor() {
    this.apiService.get<OrdenTrabajo[]>('/ordenes').subscribe({
      next: (ordenes: OrdenTrabajo[]) => {
        this.ordenes.set(ordenes);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar órdenes', err);
        this.cargando.set(false);
      },
    });
  }
}