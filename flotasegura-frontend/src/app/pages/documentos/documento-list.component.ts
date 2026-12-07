import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import {
  DocumentoVehicular,
  DocumentoVehicularRequest,
  Vehiculo,
} from '../../core/models';
import { date } from '../../core/format';

@Component({
  selector: 'app-documento-list',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Documentos vehiculares</h2>
      </div>

      <div class="selector">
        <label class="label" for="vehiculoId">Vehículo</label>
        <select
          class="input"
          id="vehiculoId"
          [value]="vehiculoId() ?? ''"
          (change)="seleccionarVehiculo($event)"
        >
          <option value="">Seleccionar vehículo</option>
          @for (vehiculo of vehiculos(); track vehiculo.id) {
            <option [value]="vehiculo.id">{{ vehiculo.placa }} - {{ vehiculo.marca }} {{ vehiculo.modelo }}</option>
          }
        </select>
      </div>

      @if (vehiculoId() !== null) {
        <form class="formulario" [formGroup]="formulario" (ngSubmit)="crear()">
          @if (error()) {
            <div class="alert-error">{{ error() }}</div>
          }
          @if (exito()) {
            <div class="alert-ok">{{ exito() }}</div>
          }

          <div class="campo">
            <label class="label" for="tipo">Tipo</label>
            <input class="input" id="tipo" type="text" formControlName="tipo" placeholder="SOAT, CITV, Tarjeta de Propiedad…" />
            @if (formulario.get('tipo')?.touched && formulario.get('tipo')?.errors?.['required']) {
              <div class="field-error">El tipo es obligatorio</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="numero">Número</label>
            <input class="input" id="numero" type="text" formControlName="numero" />
          </div>

          <div class="campo">
            <label class="label" for="fechaEmision">Fecha de emisión</label>
            <input class="input" id="fechaEmision" type="date" formControlName="fechaEmision" />
          </div>

          <div class="campo">
            <label class="label" for="fechaVencimiento">Fecha de vencimiento</label>
            <input class="input" id="fechaVencimiento" type="date" formControlName="fechaVencimiento" />
          </div>

          <div class="campo">
            <label class="label" for="archivoUrl">Archivo (URL)</label>
            <input class="input" id="archivoUrl" type="text" formControlName="archivoUrl" />
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">
              {{ guardando() ? 'Guardando…' : 'Agregar documento' }}
            </button>
          </div>
        </form>
      }

      @if (vehiculoId() === null) {
        <div class="empty-state">
          <span class="material-symbols-outlined">description</span>
          <p>Selecciona un vehículo para ver sus documentos.</p>
        </div>
      } @else if (cargando()) {
        <p class="texto-secundario">Cargando documentos…</p>
      } @else if (documentos().length === 0) {
        <div class="empty-state">
          <span class="material-symbols-outlined">description</span>
          <p>Este vehículo no tiene documentos registrados.</p>
        </div>
      } @else {
        <div class="tabla-scroll">
          <table class="table">
            <thead>
              <tr>
                <th>Tipo</th>
                <th>Número</th>
                <th>Emisión</th>
                <th>Vencimiento</th>
                <th>Archivo</th>
              </tr>
            </thead>
            <tbody>
              @for (documento of documentos(); track documento.id) {
                <tr>
                  <td>{{ documento.tipo }}</td>
                  <td>{{ documento.numero || '—' }}</td>
                  <td>{{ date(documento.fechaEmision) }}</td>
                  <td>{{ date(documento.fechaVencimiento) }}</td>
                  <td>
                    @if (documento.archivoUrl) {
                      <a class="table-actions" [href]="documento.archivoUrl" target="_blank" rel="noopener">Ver</a>
                    } @else {
                      <span>—</span>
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
        margin-bottom: 16px;
      }

      .selector {
        max-width: 360px;
        margin-bottom: 20px;
      }

      .formulario {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
        gap: 14px;
        padding: 16px;
        margin-bottom: 20px;
        background: var(--color-fondo);
        border: 1px solid var(--color-borde);
        border-radius: var(--radio-control);
      }

      .formulario .alert-error,
      .formulario .alert-ok {
        grid-column: 1 / -1;
      }

      .acciones {
        display: flex;
        align-items: flex-end;
      }

      .alert-ok {
        padding: 12px 14px;
        border: 1px solid #bbf7d0;
        border-radius: var(--radio-control);
        background: #dcfce7;
        color: #166534;
        font-size: 13px;
        font-weight: 500;
      }

      .texto-secundario {
        color: var(--color-texto-secundario);
      }

      .tabla-scroll {
        overflow-x: auto;
      }
    `,
  ],
})
export class DocumentoListComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly documentos = signal<DocumentoVehicular[]>([]);
  readonly vehiculoId = signal<number | null>(null);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly date = date;

  readonly formulario = this.fb.nonNullable.group({
    tipo: ['', [Validators.required]],
    numero: [''],
    fechaEmision: [''],
    fechaVencimiento: [''],
    archivoUrl: [''],
  });

  constructor() {
    this.api.getVehiculosFiltrados().subscribe({
      next: (vehiculos) => this.vehiculos.set(vehiculos),
      error: (err) => console.error('Error al cargar vehículos', err),
    });
  }

  seleccionarVehiculo(evento: Event): void {
    const valor = (evento.target as HTMLSelectElement).value;
    const id = valor ? Number(valor) : null;
    this.vehiculoId.set(id);
    this.error.set(null);
    this.exito.set(null);
    this.documentos.set([]);
    if (id !== null) {
      this.cargarDocumentos(id);
    }
  }

  cargarDocumentos(vehiculoId: number): void {
    this.cargando.set(true);
    this.api.getDocumentos(vehiculoId).subscribe({
      next: (documentos) => {
        this.documentos.set(documentos);
        this.cargando.set(false);
      },
      error: (err) => {
        console.error('Error al cargar documentos', err);
        this.error.set('No se pudieron cargar los documentos.');
        this.cargando.set(false);
      },
    });
  }

  crear(): void {
    const vehiculoId = this.vehiculoId();
    if (vehiculoId === null) {
      return;
    }
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const valores = this.formulario.getRawValue();
    const body: DocumentoVehicularRequest = {
      tipo: valores.tipo.trim(),
      numero: valores.numero.trim() || null,
      fechaEmision: valores.fechaEmision || null,
      fechaVencimiento: valores.fechaVencimiento || null,
      archivoUrl: valores.archivoUrl.trim() || null,
    };

    this.guardando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.api.createDocumento(vehiculoId, body).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set('Documento agregado correctamente.');
        this.formulario.reset();
        this.cargarDocumentos(vehiculoId);
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        if (err instanceof HttpErrorResponse && err.status === 400) {
          this.error.set('Datos inválidos. Revisa las fechas y el tipo de documento.');
        } else {
          this.error.set('No se pudo agregar el documento. Inténtalo de nuevo.');
        }
        console.error('Error al crear documento', err);
      },
    });
  }
}
