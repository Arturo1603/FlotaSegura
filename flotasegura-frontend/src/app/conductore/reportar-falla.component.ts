import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { AuthService } from '../core/auth.service';
import { ReporteFallaRequest, Vehiculo } from '../core/models';

@Component({
  selector: 'app-reportar-falla',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <h2 class="card-title">Reportar falla</h2>

      <form class="formulario" [formGroup]="formulario" (ngSubmit)="enviar()">
        @if (error()) {
          <div class="alert-error">{{ error() }}</div>
        }
        @if (exito()) {
          <div class="alert-ok">{{ exito() }}</div>
        }

        <div class="campo">
          <label class="label" for="vehiculoId">Vehículo</label>
          <select class="input" id="vehiculoId" formControlName="vehiculoId">
            <option [ngValue]="null">Seleccionar vehículo</option>
            @for (vehiculo of vehiculos(); track vehiculo.id) {
              <option [ngValue]="vehiculo.id">{{ vehiculo.placa }} - {{ vehiculo.marca }} {{ vehiculo.modelo }}</option>
            }
          </select>
          @if (formulario.get('vehiculoId')?.touched && formulario.get('vehiculoId')?.errors?.['required']) {
            <div class="field-error">El vehículo es obligatorio</div>
          }
        </div>

        <div class="campo">
          <label class="label" for="severidad">Severidad</label>
          <select class="input" id="severidad" formControlName="severidad">
            <option value="BAJA">BAJA</option>
            <option value="MEDIA">MEDIA</option>
            <option value="ALTA">ALTA</option>
          </select>
        </div>

        <div class="campo campo-ancho">
          <label class="label" for="descripcion">Descripción</label>
          <textarea class="input textarea" id="descripcion" rows="4" formControlName="descripcion"></textarea>
          @if (formulario.get('descripcion')?.touched && formulario.get('descripcion')?.errors?.['required']) {
            <div class="field-error">La descripción es obligatoria</div>
          }
          @if (formulario.get('descripcion')?.touched && formulario.get('descripcion')?.errors?.['minlength']) {
            <div class="field-error">La descripción debe tener al menos 10 caracteres.</div>
          }
        </div>

        <div class="campo campo-ancho">
          <label class="label" for="fotoUrl">Foto (URL, opcional)</label>
          <input class="input" id="fotoUrl" type="text" formControlName="fotoUrl" />
        </div>

        <div class="acciones">
          <button type="submit" class="btn btn-primary" [disabled]="enviando()">
            {{ enviando() ? 'Enviando…' : 'Reportar falla' }}
          </button>
        </div>
      </form>
    </section>
  `,
  styles: [
    `
      .formulario {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(240px, 1fr));
        gap: 14px;
        margin-top: 16px;
        max-width: 720px;
      }

      .formulario .alert-error,
      .formulario .alert-ok,
      .campo-ancho,
      .acciones {
        grid-column: 1 / -1;
      }

      .textarea {
        height: auto;
        padding: 10px 12px;
        resize: vertical;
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
    `,
  ],
})
export class ReportarFallaComponent {
  private readonly api = inject(ApiService);
  private readonly auth = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);

  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly enviando = signal(false);
  readonly error = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    vehiculoId: [null as number | null, [Validators.required]],
    descripcion: ['', [Validators.required, Validators.minLength(10)]],
    severidad: ['MEDIA', [Validators.required]],
    fotoUrl: [''],
  });

  constructor() {
    this.api.getVehiculosFiltrados().subscribe({
      next: (vehiculos) => this.vehiculos.set(vehiculos),
      error: (err) => console.error('Error al cargar vehículos', err),
    });
  }

  enviar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    const conductorId = this.auth.usuario()?.id;
    if (!conductorId) {
      this.error.set('No se pudo identificar al conductor de la sesión.');
      return;
    }

    const valores = this.formulario.getRawValue();
    const body: ReporteFallaRequest = {
      vehiculoId: valores.vehiculoId!,
      conductorId,
      descripcion: valores.descripcion.trim(),
      severidad: valores.severidad,
      fotoUrl: valores.fotoUrl.trim() || null,
      estado: 'ABIERTO',
    };

    this.enviando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.api.createFalla(body).subscribe({
      next: () => {
        this.enviando.set(false);
        this.formulario.reset({ severidad: 'MEDIA' });
        void this.router.navigate(['/mis-reportes']);
      },
      error: (err: unknown) => {
        this.enviando.set(false);
        if (err instanceof HttpErrorResponse && err.status === 400) {
          this.error.set('Datos inválidos. Revisa la descripción y el vehículo.');
        } else {
          this.error.set('No se pudo reportar la falla. Inténtalo de nuevo.');
        }
        console.error('Error al reportar falla', err);
      },
    });
  }
}
