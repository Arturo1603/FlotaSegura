import { Component, inject, signal, effect } from '@angular/core';
import { DatePipe } from '@angular/common';
import { Router } from '@angular/router';
import { ActivatedRoute } from '@angular/router';
import { RepuestoService } from '../core/repuesto.service';
import { MovimientoInventario } from '../core/models';
import { currency, date } from '../core/format';

@Component({
  selector: 'app-kardex-repuesto',
  imports: [DatePipe],
  template: `
    <section class="card">
      <h2 class="card-title">Kardex - {{ repuestoNombre() }}</h2>
      @if (movimientos().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">inventory</span>
          <p>No hay movimientos registrados para este repuesto.</p>
          <button class="btn btn-primary" (click)="abrirMovimientos()">Registrar entrada/salida</button>
        </div>
      } @else {
        <table class="table">
          <thead>
            <tr>
              <th>Fecha</th>
              <th>Tipo</th>
              <th>Cantidad</th>
              <th>Motivo</th>
              <th>Saldo</th>
            </tr>
          </thead>
          <tbody>
            @for (mov of movimientos(); track mov.id) {
            <tr [class.entrada]="mov.tipo === 'ENTRADA'" [class.salida]="mov.tipo === 'SALIDA'">
              <td>{{ mov.fecha | date:'dd/MM/yyyy' }}</td>
              <td>
                <span class="material-symbols-outlined"
                  [class.entrada]="mov.tipo === 'ENTRADA'"
                  [class.salida]="mov.tipo === 'SALIDA'"
                  [class.neutral]="mov.tipo !== 'ENTRADA' && mov.tipo !== 'SALIDA'">
                  {{ mov.tipo === 'ENTRADA' ? 'expand_more' : mov.tipo === 'SALIDA' ? 'remove' : 'help' }}
                </span>
                {{ mov.tipo }}
              </td>
              <td>{{ currency(mov.cantidad) }}</td>
              <td>{{ mov.motivo }}</td>
              <td class="saldo">
                {{ currency(mov.saldo ?? 0) }}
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
export class KardexRepuestoComponent {
  private readonly router = inject(Router);
  private readonly service = inject(RepuestoService);
  private readonly route = inject(ActivatedRoute);

  repuestoId = signal<number | null>(null);
  repuestoNombre = signal<string>('');
  movimientos = signal<MovimientoInventario[]>([]);

  currency = currency;
  date = date;

  constructor() {
    const nav = this.router.getCurrentNavigation();
    const state = nav?.extras?.state;
    const paramId = this.route.snapshot.paramMap.get('id');
    const id = Number(state?.['repuestoId'] ?? paramId);
    if (!Number.isNaN(id) && id > 0) {
      this.repuestoId.set(id);
      this.service.getById(id).subscribe({
        next: (repuesto) => this.repuestoNombre.set(repuesto.nombre),
        error: () => this.repuestoNombre.set(`Repuesto #${id}`),
      });
    }

    effect(() => {
      const id = this.repuestoId();
      if (id !== null) {
        this.cargarKardex();
      }
    });
  }

  cargarKardex(): void {
    this.service.getKardex(this.repuestoId()!).subscribe({
      next: (movs) => {
        this.movimientos.set(movs);
      },
      error: (err) => {
        console.error('Error al cargar kardex', err);
      },
    });
  }

  abrirMovimientos(): void {
    this.router.navigate(['/repuestos', this.repuestoId()!, 'movimientos']);
  }
}