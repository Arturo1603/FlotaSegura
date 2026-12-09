import { Component, ElementRef, inject, signal, viewChild } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { DocumentoVehicular, DocumentoVehicularRequest, Vehiculo } from '../../core/models';
import { date } from '../../core/format';

@Component({
  selector: 'app-documento-list',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <div class="cabecera">
        <h2 class="card-title">Documentos vehiculares</h2>
      </div>

      @if (error()) {
        <div class="alert-error mensaje">{{ error() }}</div>
      }

      @if (exito()) {
        <div class="alert-ok mensaje">{{ exito() }}</div>
      }

      <div class="selector">
        <label class="label" for="vehiculoId">Vehículo</label>

        <select
          class="input"
          id="vehiculoId"
          [value]="vehiculoId() ?? ''"
          [disabled]="cargandoVehiculos() || cargando() || guardando()"
          (change)="seleccionarVehiculo($event)"
        >
          <option value="">Seleccionar vehículo</option>

          @for (vehiculo of vehiculos(); track vehiculo.id) {
            <option [value]="vehiculo.id" [selected]="vehiculo.id === vehiculoId()">
              {{ vehiculo.placa }} - {{ vehiculo.marca }} {{ vehiculo.modelo }}
            </option>
          }
        </select>
      </div>

      @if (vehiculoId() !== null) {
        <form class="formulario" [formGroup]="formulario" (ngSubmit)="crear()">
          <div class="campo">
            <label class="label" for="tipo">Tipo</label>

            <input
              class="input"
              id="tipo"
              type="text"
              formControlName="tipo"
              placeholder="SOAT, CITV, Tarjeta de Propiedad…"
            />

            @if (formulario.controls.tipo.touched && formulario.controls.tipo.invalid) {
              <div class="field-error">Ingresa un tipo de máximo 30 caracteres.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="numero">Número</label>

            <input class="input" id="numero" type="text" formControlName="numero" />

            @if (formulario.controls.numero.touched && formulario.controls.numero.invalid) {
              <div class="field-error">Ingresa un número de máximo 40 caracteres.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="fechaEmision"> Fecha de emisión </label>

            <input class="input" id="fechaEmision" type="date" formControlName="fechaEmision" />

            @if (
              formulario.controls.fechaEmision.touched && formulario.controls.fechaEmision.invalid
            ) {
              <div class="field-error">La fecha de emisión es obligatoria.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="fechaVencimiento"> Fecha de vencimiento </label>

            <input
              class="input"
              id="fechaVencimiento"
              type="date"
              formControlName="fechaVencimiento"
            />
          </div>

          <div class="campo">
            <label class="label" for="archivo">Archivo adjunto</label>

            <input
              #archivoInput
              class="input"
              id="archivo"
              type="file"
              accept=".pdf,.jpg,.jpeg,.png"
              [disabled]="guardando()"
              (change)="seleccionarArchivo($event)"
            />

            <small class="texto-secundario"> PDF, JPG o PNG. Máximo 5 MB. </small>
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando() || cargando()">
              {{ guardando() ? 'Guardando…' : 'Agregar documento' }}
            </button>
          </div>
        </form>
      }

      @if (cargandoVehiculos()) {
        <p class="texto-secundario">Cargando vehículos…</p>
      } @else if (vehiculoId() === null) {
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
                      <button
                        type="button"
                        class="btn btn-secondary btn-sm"
                        (click)="descargar(documento)"
                      >
                        <span class="material-symbols-outlined"> download </span>
                        Descargar
                      </button>
                    } @else {
                      <span class="texto-secundario">Sin archivo</span>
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

      input[type='file'] {
        width: 100%;
        min-width: 0;
        padding: 6px;
        font-size: 13px;
        cursor: pointer;
      }

      input[type='file']::file-selector-button {
        background: var(--color-primario);
        color: #ffffff;
        border: none;
        border-radius: 6px;
        padding: 8px 12px;
        margin-right: 8px;
        font-size: 13px;
        font-weight: 500;
        cursor: pointer;
        transition: background 0.2s ease;
      }

      input[type='file']::file-selector-button:hover {
        background: #205a91;
      }

      input[type='file']:disabled::file-selector-button {
        opacity: 0.6;
        cursor: not-allowed;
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

      .mensaje {
        margin-bottom: 16px;
      }

      .texto-secundario {
        color: var(--color-texto-secundario);
      }

      .tabla-scroll {
        overflow-x: auto;
      }

      .btn-sm {
        padding: 4px 10px;
        font-size: 12px;
        white-space: nowrap;
      }

      .btn-sm .material-symbols-outlined {
        font-size: 18px;
      }
    `,
  ],
})
export class DocumentoListComponent {
  private readonly api = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly route = inject(ActivatedRoute);

  readonly archivoInput = viewChild<ElementRef<HTMLInputElement>>('archivoInput');

  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly documentos = signal<DocumentoVehicular[]>([]);
  readonly vehiculoId = signal<number | null>(null);
  readonly archivo = signal<File | null>(null);

  readonly cargandoVehiculos = signal(true);
  readonly cargando = signal(false);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly date = date;

  readonly formulario = this.fb.nonNullable.group({
    tipo: ['', [Validators.required, Validators.maxLength(30), Validators.pattern(/\S/)]],
    numero: ['', [Validators.required, Validators.maxLength(40), Validators.pattern(/\S/)]],
    fechaEmision: ['', Validators.required],
    fechaVencimiento: [''],
  });

  constructor() {
    this.api.getVehiculosFiltrados().subscribe({
      next: (vehiculos) => {
        this.vehiculos.set(vehiculos);
        this.cargandoVehiculos.set(false);

        const id = Number(this.route.snapshot.queryParamMap.get('vehiculoId'));

        if (vehiculos.some((v) => v.id === id)) {
          this.vehiculoId.set(id);
          this.cargarDocumentos(id);
        }
      },
      error: () => {
        this.cargandoVehiculos.set(false);
        this.error.set('No se pudieron cargar los vehículos.');
      },
    });
  }

  seleccionarVehiculo(evento: Event): void {
    if (this.guardando() || this.cargando()) {
      return;
    }

    const valor = (evento.target as HTMLSelectElement).value;
    const id = valor ? Number(valor) : null;

    this.vehiculoId.set(id);
    this.error.set(null);
    this.exito.set(null);
    this.documentos.set([]);

    this.limpiarFormulario();

    if (id !== null) {
      this.cargarDocumentos(id);
    }
  }

  seleccionarArchivo(evento: Event): void {
    const input = evento.target as HTMLInputElement;
    this.archivo.set(input.files?.[0] ?? null);
  }

  cargarDocumentos(vehiculoId: number): void {
    this.cargando.set(true);

    this.api.getDocumentos(vehiculoId).subscribe({
      next: (documentos) => {
        this.documentos.set(documentos);
        this.cargando.set(false);
      },
      error: () => {
        this.error.set('No se pudieron cargar los documentos.');
        this.cargando.set(false);
      },
    });
  }

  crear(): void {
    const vehiculoId = this.vehiculoId();

    if (vehiculoId === null || this.guardando() || this.cargando()) {
      return;
    }

    this.error.set(null);
    this.exito.set(null);

    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const valores = this.formulario.getRawValue();

    if (valores.fechaVencimiento && valores.fechaVencimiento <= valores.fechaEmision) {
      this.error.set('La fecha de vencimiento debe ser posterior a la fecha de emisión.');
      return;
    }

    const archivo = this.archivo();

    if (!archivo || archivo.size === 0) {
      this.error.set('Debes adjuntar un archivo.');
      return;
    }

    if (archivo.size > 5 * 1024 * 1024) {
      this.error.set('El archivo no puede superar los 5 MB.');
      return;
    }

    if (!/\.(pdf|jpe?g|png)$/i.test(archivo.name)) {
      this.error.set('Solo se permiten archivos PDF, JPG o PNG.');
      return;
    }

    const body: DocumentoVehicularRequest = {
      tipo: valores.tipo.trim(),
      numero: valores.numero.trim(),
      fechaEmision: valores.fechaEmision,
      fechaVencimiento: valores.fechaVencimiento || null,
      archivo,
    };

    this.guardando.set(true);

    this.api.createDocumento(vehiculoId, body).subscribe({
      next: () => {
        this.guardando.set(false);
        this.exito.set('Documento agregado correctamente.');
        this.limpiarFormulario();
        this.cargarDocumentos(vehiculoId);
      },
      error: (err: unknown) => {
        this.guardando.set(false);

        this.error.set(
          this.extraerMensaje(err, 'No se pudo agregar el documento. Inténtalo de nuevo.'),
        );
      },
    });
  }

  descargar(documento: DocumentoVehicular): void {
    this.error.set(null);

    this.api.descargarDocumento(documento.vehiculoId, documento.id).subscribe({
      next: (respuesta) => {
        if (!respuesta.body) {
          this.error.set('El archivo no está disponible.');
          return;
        }

        const disposicion = respuesta.headers.get('Content-Disposition') ?? '';

        const nombre = disposicion.match(/filename="([^"]+)"/)?.[1] ?? `documento-${documento.id}`;

        const url = URL.createObjectURL(respuesta.body);
        const enlace = document.createElement('a');

        enlace.href = url;
        enlace.download = nombre;
        enlace.click();

        setTimeout(() => URL.revokeObjectURL(url), 1000);
      },
      error: () => {
        this.error.set('No se pudo descargar el documento.');
      },
    });
  }

  private limpiarFormulario(): void {
    this.formulario.reset();
    this.archivo.set(null);

    const input = this.archivoInput()?.nativeElement;

    if (input) {
      input.value = '';
    }
  }

  private extraerMensaje(err: unknown, fallback: string): string {
    if (
      err instanceof HttpErrorResponse &&
      err.error &&
      typeof err.error === 'object' &&
      'mensaje' in err.error
    ) {
      const mensaje = (err.error as { mensaje?: unknown }).mensaje;

      if (typeof mensaje === 'string' && mensaje.trim().length > 0) {
        return mensaje;
      }
    }

    return fallback;
  }
}
