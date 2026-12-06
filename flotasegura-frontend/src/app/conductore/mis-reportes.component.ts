import { Component, inject, signal, computed } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ReporteFalla } from '../core/models';

@Component({
  selector: 'app-mis-reportes',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 16px;">
        <h2 class="card-title">Mis reportes</h2>
      </div>

      @if (fallas().length === 0) {
        <p style="color: var(--color-texto-secundario);">No hay reportes de falla.</p>
      } @else {
        <table class="table">
          <thead>
            <tr>
              <th>Falla</th>
              <th>Vehículo</th>
              <th>Descripción</th>
              <th>Severidad</th>
              <th>Estado</th>
            </tr>
          </thead>
          <tbody>
            @for (f of fallas(); track f.id) {
            <tr>
              <td>{{ f.id }}</td>
              <td>{{ f.vehiculoPlaca }}</td>
              <td>{{ f.descripcion }}</td>
              <td>{{ f.severidad }}</td>
              <td>
                @if (f.estado === 'ABIERTO' || f.estado === 'PENDIENTE') {
                  <span class="badge badge-pendiente">Pendiente</span>
                } @else if (f.estado === 'OT_CREADA' || f.estado === 'EN_PROCESO') {
                  <span class="badge badge-ot">OT creada</span>
                } @else if (f.estado === 'ATENDIDO' || f.estado === 'CERRADO') {
                  <span class="badge badge-atendido">Atendido</span>
                } @else {
                  <span class="badge badge-default">{{ f.estado }}</span>
                }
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
export class MisReportesComponent {
  private readonly apiService = inject(ApiService);
  private readonly auth = inject(AuthService);
  conductorId = computed(() => this.auth.usuario()?.id ?? null);

  fallas = signal<ReporteFalla[]>([]);

  constructor() {
    this.cargarFallas();
  }

  cargarFallas(): void {
    const id = this.conductorId();
    if (id === null) {
      this.fallas.set([]);
      return;
    }
    this.apiService.get<ReporteFalla[]>('/fallas', { conductorId: String(id) }).subscribe({
      next: (fallas: ReporteFalla[]) => {
        const fallasValidas = fallas.filter(
          (f) => f.estado === 'ABIERTO' || f.estado === 'OT_CREADA' || f.estado === 'ATENDIDO',
        );
        this.fallas.set(fallasValidas);
      },
      error: (err) => {
        console.error('Error al cargar reportes', err);
      },
    });
  }
}