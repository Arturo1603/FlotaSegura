import { Component, inject, signal, computed } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, ActivatedRoute } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { RepuestoService } from '../core/repuesto.service';
import { MovimientoInventario, MovimientoInventarioRequest } from '../core/models';
import { currency, date } from '../core/format';

@Component({
  selector: 'app-movimientos-repuesto',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <h2 class="card-title">Movimiento de inventario - {{ repuestoNombre() }}</h2>
      <form [formGroup]="form" (ngSubmit)="onSubmit()">
        @if (form.get('tipo')?.touched && form.get('tipo')?.errors?.['required']) {
          <div class="field-error">El tipo es obligatorio</div>
        }

        @if (form.get('cantidad')?.touched && form.get('cantidad')?.errors?.['required']) {
          <div class="field-error">La cantidad es obligatoria</div>
        }
        @if (form.get('cantidad')?.touched && form.get('cantidad')?.errors?.['min']) {
          <div class="field-error">La cantidad debe ser positiva</div>
        }

        @if (form.get('motivo')?.touched && form.get('motivo')?.errors?.['required']) {
          <div class="field-error">El motivo es obligatorio</div>
        }
        @if (form.get('motivo')?.touched && form.get('motivo')?.errors?.['maxlength']) {
          <div class="field-error">Máximo 150 caracteres</div>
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
          <input formControlName="cantidad" id="cantidad" type="number" min="1" required />
        </div>

        <div class="campo">
          <label class="label" for="motivo">Motivo</label>
          <input formControlName="motivo" id="motivo" type="text" placeholder="Motivo del movimiento" maxlength="150" />
        </div>

        <div style="display: flex; gap: 8px; margin-top: 20px;">
          <button type="submit" class="btn btn-primary">Registrar movimiento</button>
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
  private readonly auth = inject(AuthService);
  private readonly service = inject(RepuestoService);

  repuestoId = signal<number | null>(null);
  repuestoNombre = signal<string>('');
  currency = currency;
  date = date;
  userId = computed(() => this.auth.usuario()?.id ?? 1);
  form = new FormGroup({
    tipo: new FormControl<string>('', [Validators.required]),
    cantidad: new FormControl<number>(1, [Validators.required, Validators.min(1)]),
    motivo: new FormControl<string>('', [Validators.required, Validators.maxLength(150)]),
  });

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
  }

  onSubmit(): void {
    if (this.form.invalid) {
      return;
    }

    const valores = {
      ...this.form.value,
      usuarioId: this.userId(),
    } as MovimientoInventarioRequest;

    this.service.createMovimiento(this.repuestoId()!, valores).subscribe({
      next: (mov) => {
        this.showSuccess(`Movimiento registrado: ${mov.tipo} - ${mov.cantidad}`);
        this.router.navigate(['/repuestos', this.repuestoId()!, 'kardex']);
      },
      error: (err) => {
        console.error('Error al crear movimiento', err);
        this.showError('Error al registrar el movimiento');
      },
    });
  }

  onCancel(): void {
    this.router.navigate(['/repuestos', this.repuestoId()!, 'kardex']);
  }

  private showSuccess(mensaje: string): void {
    alert(mensaje);
  }

  private showError(mensaje: string): void {
    alert(mensaje);
  }
}