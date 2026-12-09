import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { RepuestoService } from '../core/repuesto.service';
import { MovimientoInventarioRequest } from '../core/models';

@Component({
  selector: 'app-movimientos-repuesto',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <h2 class="card-title">Movimiento de inventario - {{ repuestoNombre() }}</h2>

      @if (error()) {
        <div class="alert-error">{{ error() }}</div>
      }

      <p>
        Stock disponible: <strong>{{ stockActual() }}</strong>
      </p>

      <form [formGroup]="form" (ngSubmit)="onSubmit()">
        @if (form.get('tipo')?.touched && form.get('tipo')?.invalid) {
          <div class="field-error">El tipo es obligatorio.</div>
        }

        @if (form.get('cantidad')?.touched && form.get('cantidad')?.invalid) {
          <div class="field-error">La cantidad debe ser un número entero positivo.</div>
        }

        @if (form.get('motivo')?.touched && form.get('motivo')?.invalid) {
          <div class="field-error">Ingresa un motivo de máximo 150 caracteres.</div>
        }

        <div class="campo">
          <label class="label" for="tipo">Tipo</label>

          <select formControlName="tipo" id="tipo">
            <option value="" disabled>Seleccionar tipo</option>
            <option value="ENTRADA">ENTRADA</option>
            <option value="SALIDA">SALIDA</option>
          </select>
        </div>

        <div class="campo">
          <label class="label" for="cantidad">Cantidad</label>

          <input formControlName="cantidad" id="cantidad" type="number" min="1" step="1" />
        </div>

        <div class="campo">
          <label class="label" for="motivo">Motivo</label>

          <input
            formControlName="motivo"
            id="motivo"
            type="text"
            placeholder="Motivo del movimiento"
            maxlength="150"
          />
        </div>

        <div style="display: flex; gap: 8px; margin-top: 20px;">
          <button type="submit" class="btn btn-primary" [disabled]="guardando() || cargando()">
            {{ guardando() ? 'Registrando...' : 'Registrar movimiento' }}
          </button>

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
export class MovimientosRepuestoComponent {
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);
  private readonly service = inject(RepuestoService);

  readonly repuestoId = signal<number | null>(null);
  readonly repuestoNombre = signal('');
  readonly stockActual = signal(0);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = new FormGroup({
    tipo: new FormControl<string>('', [Validators.required]),
    cantidad: new FormControl<number>(1, [
      Validators.required,
      Validators.min(1),
      Validators.pattern(/^\d+$/),
    ]),
    motivo: new FormControl<string>('', [Validators.required, Validators.maxLength(150)]),
  });

  constructor() {
    const id = Number(this.route.snapshot.paramMap.get('id'));

    if (id > 0) {
      this.service.getById(id).subscribe({
        next: (repuesto) => {
          this.repuestoId.set(id);
          this.repuestoNombre.set(repuesto.nombre);
          this.stockActual.set(repuesto.stockActual);
          this.cargando.set(false);
        },
        error: () => {
          this.error.set('No se pudo cargar el repuesto.');
          this.cargando.set(false);
        },
      });
    } else {
      this.cargando.set(false);
      this.error.set('No se encontró el repuesto.');
    }
  }

  onSubmit(): void {
    const id = this.repuestoId();

    if (id === null || this.guardando()) {
      return;
    }

    this.error.set(null);

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue() as MovimientoInventarioRequest;

    this.guardando.set(true);

    this.service.createMovimiento(id, valores).subscribe({
      next: () => {
        this.guardando.set(false);
        this.router.navigate(['/repuestos', id, 'kardex']);
      },
      error: (err) => {
        this.guardando.set(false);
        this.error.set(err.error?.mensaje ?? 'No se pudo registrar el movimiento.');
      },
    });
  }

  onCancel(): void {
    if (this.repuestoId() !== null) {
      this.router.navigate(['/repuestos', this.repuestoId(), 'kardex']);
    } else {
      this.router.navigate(['/repuestos']);
    }
  }
}
