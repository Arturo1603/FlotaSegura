import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { Alerta } from '../../core/models';
import { dateTime } from '../../core/format';
import { AlertService } from '../../core/alert.service';

@Component({
  selector: 'app-alerta-list',
  imports: [],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Alertas</h2>
        <label class="check">
          <input
            type="checkbox"
            [checked]="soloPendientes()"
            (change)="alternarPendientes($event)"
          />
          <span>Solo pendientes</span>
        </label>
      </div>

      @if (error()) {
        <div class="alert-error">{{ error() }}</div>
      }

      @if (cargando()) {
        <p class="texto-secundario">Cargando alertas…</p>
      } @else if (alertas().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">notifications_off</span>
          <p>
            {{ soloPendientes() ? 'No hay alertas pendientes.' : 'No hay alertas registradas.' }}
          </p>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Vehículo</th>
                <th>Tipo</th>
                <th>Nivel</th>
                <th>Mensaje</th>
                <th>Fecha</th>
                <th>Estado</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              @for (alerta of alertas(); track alerta.id) {
                <tr>
                  <td>{{ alerta.vehiculoPlaca }}</td>
                  <td>{{ alerta.tipo }}</td>
                  <td>
                    @switch (alerta.nivel) {
                      @case ('ALTA') {
                        <span class="badge badge-red">Alta</span>
                      }
                      @case ('MEDIA') {
                        <span class="badge badge-amber">Media</span>
                      }
                      @default {
                        <span class="badge badge-gray">Baja</span>
                      }
                    }
                  </td>
                  <td>{{ alerta.mensaje }}</td>
                  <td>{{ dateTime(alerta.fechaGeneracion) }}</td>
                  <td>
                    @if (alerta.atendida) {
                      <span class="badge badge-green">Atendida</span>
                    } @else {
                      <span class="badge badge-blue">Pendiente</span>
                    }
                  </td>
                  <td>
                    @if (!alerta.atendida) {
                      <button
                        type="button"
                        class="btn btn-secondary btn-sm"
                        [disabled]="atendiendo() === alerta.id"
                        (click)="atender(alerta)"
                      >
                        {{ atendiendo() === alerta.id ? 'Atendiendo…' : 'Atender' }}
                      </button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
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

      .check {
        display: flex;
        align-items: center;
        gap: 8px;
        font-size: 14px;
        color: var(--color-texto);
        cursor: pointer;
      }

      .check input {
        width: 16px;
        height: 16px;
      }

      .alert-error {
        margin-bottom: 16px;
      }

      .texto-secundario {
        color: var(--color-texto-secundario);
      }

      .tabla-scroll {
        overflow-x: auto;
      }

      .btn-sm {
        height: 32px;
        padding: 0 12px;
        font-size: 13px;
      }
    `,
  ],
})
export class AlertaListComponent {
  private readonly api = inject(ApiService);
  private readonly alertService = inject(AlertService);

  readonly alertas = signal<Alerta[]>([]);
  readonly soloPendientes = signal(true);
  readonly cargando = signal(true);
  readonly atendiendo = signal<number | null>(null);
  readonly error = signal<string | null>(null);

  readonly dateTime = dateTime;

  constructor() {
    this.cargarAlertas();
  }

  cargarAlertas(): void {
    this.cargando.set(true);
    this.error.set(null);
    const filtro = this.soloPendientes() ? false : undefined;
    this.api.getAlertas(filtro).subscribe({
      next: (alertas) => {
        this.alertas.set(alertas);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar alertas', err);
        this.error.set('No se pudieron cargar las alertas.');
        this.cargando.set(false);
      },
    });
  }

  alternarPendientes(evento: Event): void {
    this.soloPendientes.set((evento.target as HTMLInputElement).checked);
    this.cargarAlertas();
  }

  atender(alerta: Alerta): void {
    this.atendiendo.set(alerta.id);
    this.error.set(null);

    this.api.atenderAlerta(alerta.id).subscribe({
      next: () => {
        this.atendiendo.set(null);
        this.cargarAlertas();
        this.alertService.refresh();
      },
      error: (err: unknown) => {
        this.atendiendo.set(null);

        if (err instanceof HttpErrorResponse) {
          this.error.set('No se pudo atender la alerta. Inténtalo de nuevo.');
        }

        console.error('Error al atender alerta', err);
      },
    });
  }
}
