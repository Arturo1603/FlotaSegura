import { Component, inject, signal } from '@angular/core';
import { Router, ActivatedRoute } from '@angular/router';
import { RepuestoService } from '../core/repuesto.service';
import { MovimientoInventario, Repuesto } from '../core/models';
import { dateTime } from '../core/format';

@Component({
  selector: 'app-kardex-repuesto',
  template: `
    <section class="card">
      <h2 class="card-title">Kardex - {{ repuestoNombre() }}</h2>

      @if (error()) {
        <div class="alert-error">{{ error() }}</div>
      }

      @if (repuesto(); as r) {
        <div class="resumen">
          <p>
            Stock actual: <strong>{{ r.stockActual }}</strong>
          </p>
          <p>
            Stock mínimo: <strong>{{ r.stockMinimo }}</strong>
          </p>

          @if (r.stockBajo) {
            <span class="badge badge-red">Alerta: Stock bajo</span>
          } @else {
            <span class="badge badge-green">Stock suficiente</span>
          }
        </div>

        <div class="acciones">
          <button class="btn btn-primary" (click)="abrirMovimientos()">
            Registrar entrada/salida
          </button>

          <button class="btn btn-secondary" (click)="volver()">Volver</button>
        </div>
      }

      @if (cargando()) {
        <p>Cargando movimientos...</p>
      } @else if (!error()) {
        @if (movimientos().length === 0) {
          <div class="empty-state">
            <span class="material-symbols-outlined">inventory</span>
            <p>No hay movimientos registrados para este repuesto.</p>
          </div>
        } @else {
          <table class="table">
            <thead>
              <tr>
                <th>Fecha</th>
                <th>Tipo</th>
                <th>Cantidad</th>
                <th>Motivo</th>
                <th>Usuario</th>
                <th>Saldo</th>
              </tr>
            </thead>

            <tbody>
              @for (mov of movimientos(); track mov.id) {
                <tr>
                  <td>{{ dateTime(mov.fecha) }}</td>
                  <td>
                    <span
                      class="badge"
                      [class.badge-green]="mov.tipo === 'ENTRADA'"
                      [class.badge-red]="mov.tipo === 'SALIDA'"
                    >
                      {{ mov.tipo }}
                    </span>
                  </td>
                  <td>{{ mov.cantidad }}</td>
                  <td>{{ mov.motivo || '—' }}</td>
                  <td>{{ mov.usuarioNombre }}</td>
                  <td>{{ mov.saldo ?? 0 }}</td>
                </tr>
              }
            </tbody>
          </table>
        }
      }
    </section>
  `,
  styles: [
    `
      .resumen {
        display: flex;
        flex-wrap: wrap;
        align-items: center;
        gap: 16px;
        margin-bottom: 16px;
      }

      .acciones {
        display: flex;
        gap: 8px;
        margin-bottom: 16px;
      }
    `,
  ],
})
export class KardexRepuestoComponent {
  private readonly router = inject(Router);
  private readonly service = inject(RepuestoService);
  private readonly route = inject(ActivatedRoute);

  readonly repuestoId = signal<number | null>(null);
  readonly repuestoNombre = signal('');
  readonly repuesto = signal<Repuesto | null>(null);
  readonly movimientos = signal<MovimientoInventario[]>([]);
  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);

  readonly dateTime = dateTime;

  constructor() {
    const id = Number(this.route.snapshot.paramMap.get('id'));

    if (id > 0) {
      this.repuestoId.set(id);

      this.service.getById(id).subscribe({
        next: (repuesto) => {
          this.repuesto.set(repuesto);
          this.repuestoNombre.set(repuesto.nombre);
          this.cargarKardex();
        },
        error: () => {
          this.cargando.set(false);
          this.error.set('No se pudo cargar el repuesto.');
        },
      });
    } else {
      this.cargando.set(false);
      this.error.set('No se encontró el repuesto.');
    }
  }

  cargarKardex(): void {
    this.service.getKardex(this.repuestoId()!).subscribe({
      next: (movimientos) => {
        this.movimientos.set(movimientos);
        this.cargando.set(false);
      },
      error: () => {
        this.cargando.set(false);
        this.error.set('No se pudo cargar el kardex.');
      },
    });
  }

  abrirMovimientos(): void {
    this.router.navigate(['/repuestos', this.repuestoId(), 'movimientos']);
  }

  volver(): void {
    this.router.navigate(['/repuestos']);
  }
}
