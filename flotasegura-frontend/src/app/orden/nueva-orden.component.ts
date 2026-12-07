import { Component, inject, signal, computed } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService } from '../core/api.service';
import { Vehiculo, OrdenTrabajo } from '../core/models';
import { Observable } from 'rxjs';

@Component({
  selector: 'app-nueva-orden',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <h2 class="card-title">{{ titulo() }}</h2>
      @if (error()) {
        <div class="alert-error" style="margin: 12px 0;">{{ error() }}</div>
      }
      <form [formGroup]="form" (ngSubmit)="onSubmit()">

        <div class="campo">
          <label class="label" for="vehiculoId">Vehículo</label>
          <select formControlName="vehiculoId" id="vehiculoId" required>
            <option value="">Seleccionar vehículo</option>
            @for (v of vehiculos(); track v.id) {
            <option [value]="v.id">{{ v.placa }} - {{ v.marca }} {{ v.modelo }} ({{ v.tipo }})</option>
            }
          </select>
          @if (form.get('vehiculoId')?.touched && form.get('vehiculoId')?.errors?.['required']) {
            <div class="field-error">El vehículo es obligatorio</div>
          }
        </div>

        <div class="campo">
          <label class="label" for="tipo">Tipo</label>
          <select formControlName="tipo" id="tipo" required>
            <option value="">Seleccionar tipo</option>
            <option value="PREVENTIVO">PREVENTIVO</option>
            <option value="CORRECTIVO">CORRECTIVO</option>
          </select>
          @if (form.get('tipo')?.touched) {
            @if (esPreventa() && !programacionId()) {
              <div class="field-error">La programación es obligatoria para órdenes preventivas</div>
            }
            @if (!esPreventa() && !reporteId()) {
              <div class="field-error">El reporte es obligatorio para órdenes correctivas</div>
            }
          }
        </div>

        @if (esPreventa()) {
          <div class="campo">
            <label class="label" for="programacionId">Programación ID</label>
            <input formControlName="programacionId" id="programacionId" type="number" placeholder="ID programación" />
          </div>
        }

        @if (!esPreventa()) {
          <div class="campo">
            <label class="label" for="reporteId">Reporte ID</label>
            <input formControlName="reporteId" id="reporteId" type="number" placeholder="ID reporte" />
          </div>
        }

        <div class="campo">
          <label class="label" for="mecanicoId">Mecánico ID</label>
          <input formControlName="mecanicoId" id="mecanicoId" type="number" required />
          @if (form.get('mecanicoId')?.touched && form.get('mecanicoId')?.errors?.['required']) {
            <div class="field-error">El mecánico es obligatorio</div>
          }
        </div>

        <div class="campo">
          <label class="label" for="descripcion">Descripción</label>
          <input formControlName="descripcion" id="descripcion" type="text" placeholder="Descripción de la orden" />
        </div>

        <div class="campo">
          <label class="label" for="kmIngreso">Km Ingreso</label>
          <input formControlName="kmIngreso" id="kmIngreso" type="number" />
        </div>

        <div class="campo">
          <label class="label" for="costoManoObra">Costo Mano de Obra</label>
          <input formControlName="costoManoObra" id="costoManoObra" type="number" required />
          @if (form.get('costoManoObra')?.touched && form.get('costoManoObra')?.errors?.['required']) {
            <div class="field-error">El costo de mano de obra es obligatorio</div>
          }
          @if (form.get('costoManoObra')?.touched && form.get('costoManoObra')?.errors?.['min']) {
            <div class="field-error">El costo de mano deobra debe ser como mínimo 0</div>
          }
        </div>

        <div class="campo">
          <label class="label" for="codigo">Código</label>
          <input formControlName="codigo" id="codigo" type="text" placeholder="Código opcional (backend lo genera si está vacío)" />
        </div>

        <div style="display: flex; gap: 8px; margin-top: 20px;">
          <button type="submit" class="btn btn-primary">Crear orden</button>
          <button type="button" class="btn btn-secondary" (click)="onCancel()">Cancelar</button>
        </div>
      </form>
    </section>
  `,
  styles: [
    `
      .campo {
        margin-bottom: 16px;
      }
    `,
  ],
})
export class NuevaOrdenComponent {
  private readonly apiService = inject(ApiService);
  private readonly router = inject(Router);

  titulo = signal<string>('Nueva orden de trabajo');
  error = signal<string | null>(null);
  vehiculos = signal<Vehiculo[]>([]);

  esPreventa = computed(() => this.form.get('tipo')?.value === 'PREVENTIVO');
  programacionId = computed(() => this.form.get('programacionId')?.value);
  reporteId = computed(() => this.form.get('reporteId')?.value);

  form = new FormGroup({
    vehiculoId: new FormControl<number | null>(null, [Validators.required]),
    tipo: new FormControl<string>('', [Validators.required]),
    programacionId: new FormControl<number | null>(null),
    reporteId: new FormControl<number | null>(null),
    mecanicoId: new FormControl<number | null>(null, [Validators.required]),
    descripcion: new FormControl<string>(''),
    kmIngreso: new FormControl<number | null>(null),
    costoManoObra: new FormControl<number | null>(null, [Validators.required]),
    codigo: new FormControl<string>(''),
  });

  constructor() {
    this.cargarVehiculos();
  }

  cargarVehiculos(): void {
    this.apiService.get<Vehiculo[]>('/vehiculos').subscribe({
      next: (vehiculos: Vehiculo[]) => {
        this.vehiculos.set(vehiculos);
      },
      error: (err) => {
        console.error('Error al cargar vehículos', err);
      },
    });
  }

  onSubmit(): void {
    this.error.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue();
    const tipo = valores.tipo;

    if (tipo === 'PREVENTIVO' && (valores.programacionId === null || valores.programacionId === undefined)) {
      this.error.set('Una orden preventiva requiere una programación.');
      return;
    }

    if (tipo === 'CORRECTIVO' && (valores.reporteId === null || valores.reporteId === undefined)) {
      this.error.set('Una orden correctiva requiere un reporte de falla.');
      return;
    }

    const body = {
      vehiculoId: valores.vehiculoId,
      tipo,
      mecanicoId: valores.mecanicoId,
      kmIngreso: valores.kmIngreso,
      costoManoObra: valores.costoManoObra,
      codigo: (valores.codigo ?? '').trim() || null,
      programacionId: tipo === 'PREVENTIVO' ? valores.programacionId : null,
      reporteId: tipo === 'CORRECTIVO' ? valores.reporteId : null,
    };

    this.apiService.post<OrdenTrabajo>('/ordenes', body).subscribe({
      next: () => {
        this.router.navigate(['/ordenes']);
      },
      error: (err) => {
        console.error('Error al crear orden', err);
        this.error.set('No se pudo crear la orden. Revisa los datos e inténtalo de nuevo.');
      },
    });
  }

  onCancel(): void {
    this.router.navigate(['/ordenes']);
  }
}