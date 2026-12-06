import { Component, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { RouterLink } from '@angular/router';
import { RepuestoService } from '../core/repuesto.service';
import { Repuesto } from '../core/models';
import { currency, date } from '../core/format';

@Component({
  selector: 'app-repuesto-list',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
        <h2 class="card-title">Repuestos</h2>
        <button
          class="btn btn-primary"
          routerLink="/repuestos/nuevo"
          aria-label="Nuevo repuesto"
        >
          <span class="material-symbols-outlined">add</span>
          Nuevo repuesto
        </button>
      </div>

      @if (repuestos().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay repuestos registrados.</p>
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
  styles: [],
})
export class RepListComponent {
  private readonly router = inject(Router);
  private readonly service = inject(RepuestoService);

  repuestos = signal<Repuesto[]>([]);

  constructor() {
    this.service.list().subscribe({
      next: (repuestos: Repuesto[]) => {
        this.repuestos.set(repuestos);
      },
      error: (err) => {
        console.error('Error al cargar repuestos', err);
      },
    });
  }

  currency = currency;
  date = date;
}