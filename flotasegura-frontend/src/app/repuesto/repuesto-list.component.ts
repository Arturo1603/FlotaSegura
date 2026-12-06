import { Component, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { RepuestoService } from '../core/repuesto.service';
import { Repuesto } from '../core/models';
import { currency } from '../core/format';

@Component({
  selector: 'app-repuesto-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
        <h2 class="card-title">Repuestos</h2>
        <a
          class="btn btn-primary"
          routerLink="/repuestos/nuevo"
          aria-label="Nuevo repuesto"
        >
          <span class="material-symbols-outlined">add</span>
          Nuevo repuesto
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
      } @else if (repuestos().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay repuestos registrados.</p>
        <a class="btn btn-primary" routerLink="/repuestos/nuevo">Nuevo repuesto</a>
      } @else {
        <table class="table">
          <thead>
            <tr>
              <th>Código</th>
              <th>Nombre</th>
              <th>Stock actual</th>
              <th>Stock mínimo</th>
              <th>Costo unitario</th>
              <th>Acciones</th>
            </tr>
          </thead>
          <tbody>
            @for (r of repuestos(); track r.id) {
            <tr>
              <td>{{ r.codigo }}</td>
              <td>{{ r.nombre }}</td>
              <td>{{ currency(r.stockActual) }}</td>
              <td>{{ currency(r.stockMinimo) }}</td>
              <td>{{ currency(r.costoUnitario) }}</td>
              <td>
                <button
                  class="btn btn-secondary btn-sm"
                  routerLink="/repuestos/{{ r.id }}/kardex"
                  aria-label="Ver kardex"
                >
                  Kardex
                </button>
                <button
                  class="btn btn-secondary btn-sm"
                  routerLink="/repuestos/{{ r.id }}/movimientos"
                  aria-label="Ver movimientos"
                >
                  Movimientos
                </button>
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
export class RepListComponent {
  private readonly router = inject(Router);
  private readonly service = inject(RepuestoService);
  cargando = signal(true);

  repuestos = signal<Repuesto[]>([]);

  constructor() {
    this.service.list().subscribe({
      next: (repuestos: Repuesto[]) => {
        this.repuestos.set(repuestos);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar repuestos', err);
        this.cargando.set(false);
      },
    });
  }

  currency = currency;
}