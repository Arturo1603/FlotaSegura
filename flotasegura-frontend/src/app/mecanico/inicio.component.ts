import { Component, inject, signal, computed } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { OrdenTrabajo } from '../core/models';

@Component({
  selector: 'app-inicio',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
        <h2 class="card-title">Inicio mecánico</h2>
      </div>

      @if (ordenes().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay órdenes asignadas.</p>
      } @else {
        <div class="ordenes-group">
          @for (o of ordenesABiertas(); track o.id) {
          <div class="orden-item">
            <span class="orden-codigo">Código: {{ o.codigo }}</span>
            <span class="orden-estado">Estado: ABIERTA</span>
            <div>Vehículo: {{ o.vehiculoPlaca }}</div>
            <div>Mecánico: {{ o.mecanicoNombre }}</div>
          </div>
          }
          @empty {
          <p>No hay órdenes ABIERTAS.</p>
          }
        </div>
      }

      @if (ordenesEnProceso().length > 0) {
        <div class="ordenes-group">
          @for (o of ordenesEnProceso(); track o.id) {
          <div class="orden-item">
            <span class="orden-codigo">Código: {{ o.codigo }}</span>
            <span class="orden-estado">Estado: EN_PROCESO</span>
            <div>Vehículo: {{ o.vehiculoPlaca }}</div>
            <div>Mecánico: {{ o.mecanicoNombre }}</div>
          </div>
          }
          @empty {
          <p>No hay órdenes EN_PROCESO.</p>
          }
        </div>
      }

      @if (ordenesCerradas().length > 0) {
        <div class="ordenes-group">
          @for (o of ordenesCerradas(); track o.id) {
          <div class="orden-item">
            <span class="orden-codigo">Código: {{ o.codigo }}</span>
            <span class="orden-estado">Estado: CERRADA</span>
            <div>Vehículo: {{ o.vehiculoPlaca }}</div>
            <div>Mecánico: {{ o.mecanicoNombre }}</div>
          </div>
          }
          @empty {
          <p>No hay órdenes CERRADAS.</p>
          }
        </div>
      }
    </section>
  `,
  styles: [],
})
export class InicioComponent {
  private readonly apiService = inject(ApiService);
  private readonly auth = inject(AuthService);
  mecanicoId = computed(() => this.auth.usuario()?.id ?? null);

  ordenes = signal<OrdenTrabajo[]>([]);
  ordenesABiertas = signal<OrdenTrabajo[]>([]);
  ordenesEnProceso = signal<OrdenTrabajo[]>([]);
  ordenesCerradas = signal<OrdenTrabajo[]>([]);

  constructor() {
    this.cargarOrdenes();
  }

  cargarOrdenes(): void {
    const id = this.mecanicoId();
    if (id === null) {
      this.ordenes.set([]);
      this.ordenesABiertas.set([]);
      this.ordenesEnProceso.set([]);
      this.ordenesCerradas.set([]);
      return;
    }
    this.apiService.get<OrdenTrabajo[]>('/ordenes', { mecanicoId: String(id) }).subscribe({
      next: (ordenes: OrdenTrabajo[]) => {
        this.ordenes.set(ordenes);
        this.ordenesABiertas.set(ordenes.filter((o) => o.estado === 'ABIERTA'));
        this.ordenesEnProceso.set(ordenes.filter((o) => o.estado === 'EN_PROCESO'));
        this.ordenesCerradas.set(ordenes.filter((o) => o.estado === 'CERRADA'));
      },
      error: (err) => {
        console.error('Error al cargar órdenes', err);
      },
    });
  }
}