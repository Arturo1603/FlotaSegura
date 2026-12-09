import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import {
  DetalleOrdenRepuesto,
  HistorialEstadoOrden,
  OrdenTrabajo,
  Repuesto,
} from '../core/models';
import { currency, dateTime, km } from '../core/format';

@Component({
  selector: 'app-orden-detalle',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="card">
      <div class="cabecera">
        <div class="titulo">
          <h2 class="card-title">
            @if (orden(); as o) {
              Orden {{ o.codigo }}
            } @else {
              Orden de trabajo
            }
          </h2>
          @if (orden(); as o) {
            <span [class]="estadoClase(o.estado)">{{ o.estado }}</span>
          }
        </div>
        <a class="btn btn-secondary" routerLink="/ordenes">Volver a órdenes</a>
      </div>

      @if (mensaje()) {
        <div class="alert-ok">{{ mensaje() }}</div>
      }
      @if (error()) {
        <div class="alert-error">{{ error() }}</div>
      }

      @if (cargando()) {
        <p class="vacio">Cargando orden…</p>
      } @else if (orden(); as o) {
        <div class="datos">
          <div class="dato">
            <span class="label">Vehículo</span>
            <span>{{ o.vehiculoPlaca }}</span>
          </div>
          <div class="dato">
            <span class="label">Tipo</span>
            <span>{{ o.tipo }}</span>
          </div>
          <div class="dato">
            <span class="label">Mecánico</span>
            <span>{{ o.mecanicoNombre }}</span>
          </div>
          <div class="dato">
            <span class="label">Km ingreso</span>
            <span>{{ km(o.kmIngreso) }}</span>
          </div>
          <div class="dato">
            <span class="label">Costo mano de obra</span>
            <span>{{ currency(o.costoManoObra) }}</span>
          </div>
          <div class="dato">
            <span class="label">Costo total</span>
            <span>{{ currency(o.costoTotal) }}</span>
          </div>
          <div class="dato">
            <span class="label">Fecha apertura</span>
            <span>{{ dateTime(o.fechaApertura) }}</span>
          </div>
          <div class="dato">
            <span class="label">Fecha cierre</span>
            <span>{{ dateTime(o.fechaCierre) }}</span>
          </div>
        </div>

        @if (puedeOperar()) {
          <div class="operaciones">
            <form class="panel" [formGroup]="estadoForm" (ngSubmit)="cambiarEstado()">
              <h3 class="card-title">Cambiar estado</h3>
              <div class="campo">
                <label class="label" for="estado">Nuevo estado</label>
                <select class="input" id="estado" formControlName="estado">
                  <option value="">Seleccionar estado</option>
                  @for (siguiente of siguientesEstados(); track siguiente) {
                    <option [value]="siguiente">{{ siguiente }}</option>
                  }
                </select>
              </div>
              <div class="campo">
                <label class="label" for="comentario">Comentario (opcional)</label>
                <textarea
                  class="input textarea"
                  id="comentario"
                  rows="2"
                  formControlName="comentario"
                ></textarea>
              </div>
              <button
                type="submit"
                class="btn btn-primary"
                [disabled]="enviandoEstado() || estadoForm.invalid"
              >
                {{ enviandoEstado() ? 'Actualizando…' : 'Cambiar estado' }}
              </button>
            </form>

            <form class="panel" [formGroup]="repuestoForm" (ngSubmit)="consumirRepuesto()">
              <h3 class="card-title">Consumir repuesto</h3>
              <div class="campo">
                <label class="label" for="repuestoId">Repuesto</label>
                <select class="input" id="repuestoId" formControlName="repuestoId">
                  <option [ngValue]="null">Seleccionar repuesto</option>
                  @for (repuesto of repuestos(); track repuesto.id) {
                    <option [ngValue]="repuesto.id">
                      {{ repuesto.codigo }} - {{ repuesto.nombre }} (stock: {{ repuesto.stockActual }})
                    </option>
                  }
                </select>
              </div>
              <div class="campo">
                <label class="label" for="cantidad">Cantidad</label>
                <input
                  class="input"
                  id="cantidad"
                  type="number"
                  min="1"
                  formControlName="cantidad"
                />
                @if (repuestoForm.controls.repuestoId.value !== null) {
                  <span class="ayuda">Stock disponible: {{ stockSeleccionado() }}</span>
                }
              </div>
              <button
                type="submit"
                class="btn btn-primary"
                [disabled]="enviandoRepuesto() || repuestoForm.invalid"
              >
                {{ enviandoRepuesto() ? 'Consumiendo…' : 'Consumir repuesto' }}
              </button>
            </form>
          </div>
        }

        <h3 class="card-title seccion">Historial</h3>
        @if (historial().length === 0) {
          <p class="vacio">Sin cambios de estado registrados.</p>
        } @else {
          <table class="table">
            <thead>
              <tr>
                <th>Cambio</th>
                <th>Usuario</th>
                <th>Fecha</th>
                <th>Comentario</th>
              </tr>
            </thead>
            <tbody>
              @for (h of historial(); track h.id) {
                <tr>
                  <td>{{ h.estadoAnterior || '—' }} → {{ h.estadoNuevo }}</td>
                  <td>{{ h.usuarioNombre }}</td>
                  <td>{{ dateTime(h.fecha) }}</td>
                  <td>{{ h.comentario || '—' }}</td>
                </tr>
              }
            </tbody>
          </table>
        }

        <h3 class="card-title seccion">Repuestos consumidos</h3>
        @if (detalles().length === 0) {
          <p class="vacio">Sin repuestos consumidos.</p>
        } @else {
          <table class="table">
            <thead>
              <tr>
                <th>Repuesto</th>
                <th>Cantidad</th>
                <th>Costo unitario</th>
                <th>Subtotal</th>
              </tr>
            </thead>
            <tbody>
              @for (d of detalles(); track d.id) {
                <tr>
                  <td>{{ d.repuestoNombre }}</td>
                  <td>{{ d.cantidad }}</td>
                  <td>{{ currency(d.costoUnitario) }}</td>
                  <td>{{ currency(d.subtotal) }}</td>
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
      .cabecera {
        display: flex;
        justify-content: space-between;
        align-items: center;
        gap: 12px;
        margin-bottom: 16px;
        flex-wrap: wrap;
      }

      .titulo {
        display: flex;
        align-items: center;
        gap: 12px;
      }

      .datos {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
        gap: 14px;
        margin: 16px 0;
      }

      .dato {
        display: grid;
        gap: 4px;
      }

      .dato .label {
        margin-bottom: 0;
      }

      .operaciones {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
        gap: 16px;
        margin: 16px 0;
      }

      .panel {
        display: grid;
        gap: 10px;
        padding: 14px;
        border: 1px solid var(--color-borde);
        border-radius: var(--radio-tarjeta);
      }

      .seccion {
        margin: 20px 0 10px;
      }

      .vacio {
        color: var(--color-texto-secundario);
        font-size: 13px;
      }

      .ayuda {
        color: var(--color-texto-secundario);
        font-size: 12px;
      }

      .alert-ok {
        margin-bottom: 16px;
        padding: 12px 14px;
        border: 1px solid #bbf7d0;
        border-radius: var(--radio-control);
        background: #dcfce7;
        color: #166534;
        font-size: 13px;
        font-weight: 500;
      }

      .alert-error {
        margin-bottom: 16px;
      }

      .textarea {
        height: auto;
        resize: vertical;
      }
    `,
  ],
})
export class OrdenDetalleComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly fb = inject(FormBuilder);

  private readonly ordenId = Number(this.route.snapshot.paramMap.get('id'));

  currency = currency;
  dateTime = dateTime;
  km = km;

  readonly orden = signal<OrdenTrabajo | null>(null);
  readonly historial = signal<HistorialEstadoOrden[]>([]);
  readonly detalles = signal<DetalleOrdenRepuesto[]>([]);
  readonly repuestos = signal<Repuesto[]>([]);
  readonly cargando = signal(true);
  readonly mensaje = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly enviandoEstado = signal(false);
  readonly enviandoRepuesto = signal(false);

  readonly estadoForm = this.fb.nonNullable.group({
    estado: ['', [Validators.required]],
    comentario: [''],
  });

  readonly repuestoForm = this.fb.group({
    repuestoId: [null as number | null, [Validators.required]],
    cantidad: [1, [Validators.required, Validators.min(1)]],
  });

  constructor() {
    this.cargar();
  }

  cargar(): void {
    if (!Number.isFinite(this.ordenId) || this.ordenId <= 0) {
      this.error.set('No se pudo identificar la orden de trabajo.');
      this.cargando.set(false);
      return;
    }
    this.cargando.set(true);
    this.error.set(null);
    forkJoin({
      orden: this.api.get<OrdenTrabajo>(`/ordenes/${this.ordenId}`),
      historial: this.api.get<HistorialEstadoOrden[]>(`/ordenes/${this.ordenId}/historial`),
      detalles: this.api.get<DetalleOrdenRepuesto[]>(`/ordenes/${this.ordenId}/repuestos`),
      repuestos: this.api.get<Repuesto[]>('/repuestos'),
    }).subscribe({
      next: ({ orden, historial, detalles, repuestos }) => {
        this.orden.set(orden);
        this.historial.set(historial);
        this.detalles.set(detalles);
        this.repuestos.set(repuestos);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar la orden de trabajo', err);
        this.error.set('No se pudo cargar la orden de trabajo.');
        this.cargando.set(false);
      },
    });
  }

  puedeOperar(): boolean {
    const estado = this.orden()?.estado;
    return estado !== undefined && estado !== 'CERRADA' && estado !== 'ANULADA';
  }

  siguientesEstados(): string[] {
    const estado = this.orden()?.estado;
    if (estado === 'ABIERTA') {
      return ['EN_PROCESO', 'ANULADA'];
    }
    if (estado === 'EN_PROCESO') {
      return ['CERRADA'];
    }
    return [];
  }

  stockSeleccionado(): number {
    const repuestoId = this.repuestoForm.controls.repuestoId.value;
    if (repuestoId === null) {
      return 0;
    }
    const repuesto = this.repuestos().find((item) => item.id === repuestoId);
    return repuesto?.stockActual ?? 0;
  }

  cambiarEstado(): void {
    if (this.estadoForm.invalid) {
      this.estadoForm.markAllAsTouched();
      return;
    }
    const valores = this.estadoForm.getRawValue();
    this.enviandoEstado.set(true);
    this.mensaje.set(null);
    this.error.set(null);
    this.api
      .patch<OrdenTrabajo>(`/ordenes/${this.ordenId}/estado`, {
        estado: valores.estado,
        usuarioId: this.auth.usuario()?.id,
        comentario: valores.comentario.trim() || null,
      })
      .subscribe({
        next: () => {
          this.enviandoEstado.set(false);
          this.mensaje.set('Estado actualizado correctamente.');
          this.estadoForm.reset({ estado: '', comentario: '' });
          this.cargar();
        },
        error: (err) => {
          this.enviandoEstado.set(false);
          this.error.set(this.mensajeDeError(err, 'No se pudo cambiar el estado de la orden.'));
        },
      });
  }

  consumirRepuesto(): void {
    if (this.repuestoForm.invalid) {
      this.repuestoForm.markAllAsTouched();
      return;
    }
    const valores = this.repuestoForm.getRawValue();
    const cantidad = valores.cantidad;
    if (valores.repuestoId === null) {
      return;
    }
    if (cantidad === null || cantidad < 1) {
      this.error.set('La cantidad debe ser al menos 1.');
      return;
    }
    if (cantidad > this.stockSeleccionado()) {
      this.error.set('La cantidad no puede superar el stock disponible.');
      return;
    }
    this.enviandoRepuesto.set(true);
    this.mensaje.set(null);
    this.error.set(null);
    this.api
      .post<DetalleOrdenRepuesto>(`/ordenes/${this.ordenId}/repuestos`, {
        repuestoId: valores.repuestoId,
        cantidad: valores.cantidad,
      })
      .subscribe({
        next: () => {
          this.enviandoRepuesto.set(false);
          this.mensaje.set('Repuesto consumido correctamente.');
          this.repuestoForm.reset({ repuestoId: null, cantidad: 1 });
          this.cargar();
        },
        error: (err) => {
          this.enviandoRepuesto.set(false);
          this.error.set(this.mensajeDeError(err, 'No se pudo consumir el repuesto.'));
        },
      });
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

  private mensajeDeError(err: unknown, porDefecto: string): string {
    if (err instanceof HttpErrorResponse && (err.status === 400 || err.status === 422)) {
      const cuerpo = err.error as { message?: unknown; mensaje?: unknown } | null;
      if (typeof cuerpo?.message === 'string' && cuerpo.message.trim().length > 0) {
        return cuerpo.message;
      }
      if (typeof cuerpo?.mensaje === 'string' && cuerpo.mensaje.trim().length > 0) {
        return cuerpo.mensaje;
      }
    }
    return porDefecto;
  }
}
