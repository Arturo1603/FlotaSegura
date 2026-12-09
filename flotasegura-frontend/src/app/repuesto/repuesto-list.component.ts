import { Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { RepuestoService } from '../core/repuesto.service';
import { Repuesto } from '../core/models';
import { currency } from '../core/format';

@Component({
  selector: 'app-repuesto-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Repuestos</h2>

        <a class="btn btn-primary" routerLink="/repuestos/nuevo" aria-label="Nuevo repuesto">
          <span class="material-symbols-outlined">add</span>
          Nuevo repuesto
        </a>
      </div>

      @if (cargando()) {
        <p>Cargando repuestos...</p>
      } @else if (error()) {
        <div class="alert-error">{{ error() }}</div>
      } @else {
        <div class="indicadores">
          <div class="kpi">
            <span class="kpi-label">Total de repuestos</span>
            <span class="kpi-value">{{ repuestos().length }}</span>
          </div>

          <div class="kpi">
            <span class="kpi-label">Stock suficiente</span>
            <span class="kpi-value">{{ stockSuficiente() }}</span>
          </div>

          <div class="kpi">
            <span class="kpi-label">Stock bajo</span>
            <span class="kpi-value">{{ bajoStock() }}</span>
          </div>
        </div>

        @if (bajoStock() > 0) {
          <div class="aviso-stock">
            <span class="material-symbols-outlined">warning</span>
            Hay {{ bajoStock() }} repuesto(s) por debajo del stock mínimo.
          </div>
        }

        @if (repuestos().length === 0) {
          <p>No hay repuestos registrados.</p>
        } @else {
          <div class="tabla-scroll">
            <table class="table">
              <thead>
                <tr>
                  <th>Código</th>
                  <th>Nombre</th>
                  <th>Stock actual</th>
                  <th>Stock mínimo</th>
                  <th>Costo unitario</th>
                  <th>Estado</th>
                  <th>Acciones</th>
                </tr>
              </thead>

              <tbody>
                @for (r of repuestos(); track r.id) {
                  <tr>
                    <td>{{ r.codigo }}</td>
                    <td>{{ r.nombre }}</td>
                    <td>{{ r.stockActual }}</td>
                    <td>{{ r.stockMinimo }}</td>
                    <td>{{ currency(r.costoUnitario) }}</td>

                    <td>
                      <span
                        class="badge"
                        [class.badge-red]="r.stockBajo"
                        [class.badge-green]="!r.stockBajo"
                      >
                        {{ r.stockBajo ? 'Stock bajo' : 'Suficiente' }}
                      </span>
                    </td>

                    <td>
                      <div class="acciones">
                        <button
                          class="btn btn-secondary btn-sm"
                          [routerLink]="['/repuestos', r.id, 'kardex']"
                        >
                          Kardex
                        </button>

                        <button
                          class="btn btn-secondary btn-sm"
                          [routerLink]="['/repuestos', r.id, 'movimientos']"
                        >
                          Movimientos
                        </button>
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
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

      .cabecera a {
        text-decoration: none;
      }

      .indicadores {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
        gap: 12px;
        margin-bottom: 20px;
      }

      .aviso-stock {
        display: flex;
        align-items: center;
        gap: 8px;
        padding: 12px;
        margin-bottom: 16px;
        color: #92400e;
        background: #fef3c7;
        border-radius: var(--radio-control);
      }

      .tabla-scroll {
        overflow-x: auto;
      }

      .acciones {
        display: flex;
        gap: 8px;
      }
    `,
  ],
})
export class RepListComponent {
  private readonly service = inject(RepuestoService);

  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);
  readonly repuestos = signal<Repuesto[]>([]);

  readonly bajoStock = computed(() => this.repuestos().filter((r) => r.stockBajo).length);

  readonly stockSuficiente = computed(() => this.repuestos().length - this.bajoStock());

  readonly currency = currency;

  constructor() {
    this.service.list().subscribe({
      next: (repuestos) => {
        this.repuestos.set(repuestos);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set('No se pudieron cargar los repuestos.');
        this.cargando.set(false);
      },
    });
  }
}
