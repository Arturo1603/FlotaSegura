import { Component, inject, signal } from '@angular/core';
import { FormControl, FormGroup, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { Repuesto, RepuestoRequest } from '../core/models';
import { RepuestoService } from '../core/repuesto.service';
import { currency } from '../core/format';

@Component({
  selector: 'app-formulario-repuesto',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <h2 class="card-title">{{ titulo() }}</h2>
      <form [formGroup]="form" (ngSubmit)="onSubmit()">
        @if (form.get('codigo')?.touched && form.get('codigo')?.errors?.['required']) {
          <div class="field-error">El código es obligatorio</div>
        }
        @if (form.get('codigo')?.touched && form.get('codigo')?.errors?.['maxlength']) {
          <div class="field-error">Máximo 20 caracteres</div>
        }

        @if (form.get('nombre')?.touched && form.get('nombre')?.errors?.['required']) {
          <div class="field-error">El nombre es obligatorio</div>
        }
        @if (form.get('nombre')?.touched && form.get('nombre')?.errors?.['maxlength']) {
          <div class="field-error">Máximo 100 caracteres</div>
        }

        @if (form.get('unidadMedida')?.touched && form.get('unidadMedida')?.errors?.['required']) {
          <div class="field-error">La unidad de medida es obligatoria</div>
        }
        @if (form.get('unidadMedida')?.touched && form.get('unidadMedida')?.errors?.['maxlength']) {
          <div class="field-error">Máximo 10 caracteres</div>
        }

        @if (form.get('stockMinimo')?.touched && form.get('stockMinimo')?.errors?.['required']) {
          <div class="field-error">El stock mínimo es obligatorio</div>
        }
        @if (form.get('stockMinimo')?.touched && form.get('stockMinimo')?.errors?.['min']) {
          <div class="field-error">El stock mínimo debe ser como mínimo 0</div>
        }

        @if (form.get('costoUnitario')?.touched && form.get('costoUnitario')?.errors?.['required']) {
          <div class="field-error">El costo unitario es obligatorio</div>
        }
        @if (form.get('costoUnitario')?.touched && form.get('costoUnitario')?.errors?.['min']) {
          <div class="field-error">El costo unitario debe ser como mínimo 0</div>
        }

        <div class="campo">
          <label class="label" for="codigo">Código</label>
          <input formControlName="codigo" id="codigo" type="text" placeholder="EJ: REP-010" />
        </div>

        <div class="campo">
          <label class="label" for="nombre">Nombre</label>
          <input formControlName="nombre" id="nombre" type="text" placeholder="EJ: Filtro de aire nuevo" />
        </div>

        <div class="campo">
          <label class="label" for="unidadMedida">Unidad de medida</label>
          <input formControlName="unidadMedida" id="unidadMedida" type="text" placeholder="EJ: UNIT" />
        </div>

        <div class="campo">
          <label class="label" for="stockMinimo">Stock mínimo</label>
          <input formControlName="stockMinimo" id="stockMinimo" type="number" min="0" />
        </div>

        <div class="campo">
          <label class="label" for="costoUnitario">Costo unitario</label>
          <input formControlName="costoUnitario" id="costoUnitario" type="number" min="0" step="0.01" />
        </div>

        <div style="display: flex; gap: 8px; margin-top: 20px;">
          <button type="submit" class="btn btn-primary">Guardar repuesto</button>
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
export class FormularioRepuestoComponent {
  private readonly router = inject(Router);
  private readonly service = inject(RepuestoService);

  titulo = signal<string>('Nuevo repuesto');
  modoEdicion = signal<boolean>(false);
  repuestoId = signal<number | null>(null);

  form = new FormGroup({
    codigo: new FormControl<string>('', [Validators.required, Validators.maxLength(20)]),
    nombre: new FormControl<string>('', [Validators.required, Validators.maxLength(100)]),
    unidadMedida: new FormControl<string>('', [Validators.required, Validators.maxLength(10)]),
    stockMinimo: new FormControl<number>(0, [Validators.required, Validators.min(0)]),
    costoUnitario: new FormControl<number>(0, [Validators.required, Validators.min(0)]),
    stockActual: new FormControl<number>(0, [Validators.required, Validators.min(0)]),
  });

  constructor() {
    const nav = this.router.getCurrentNavigation();
    const state = nav?.extras?.state;
    if (state && state['modo'] === 'editar' && state['id']) {
      this.modoEdicion.set(true);
      this.repuestoId.set(state['id']);
      const repuesto = state['repuesto'];
      if (repuesto) {
        this.form.setValue({
          codigo: repuesto.codigo,
          nombre: repuesto.nombre,
          unidadMedida: repuesto.unidadMedida ?? '',
          stockMinimo: repuesto.stockMinimo,
          costoUnitario: repuesto.costoUnitario,
          stockActual: repuesto.stockActual ?? 0,
        });
      }
    }
  }

  onSubmit(): void {
    if (this.form.invalid) {
      return;
    }

    const valores = this.form.value as RepuestoRequest;

    if (this.modoEdicion() && this.repuestoId()) {
      this.service.update(this.repuestoId()!, valores).subscribe({
        next: () => {
          this.showSuccess('Repuesto actualizado correctamente');
          this.router.navigate(['/repuestos']);
        },
        error: (err) => {
          console.error('Error al actualizar repuesto', err);
          this.showError('Error al actualizar el repuesto');
        },
      });
    } else {
      this.service.create(valores).subscribe({
        next: () => {
          this.showSuccess('Repuesto creado correctamente');
          this.router.navigate(['/repuestos']);
        },
        error: (err) => {
          console.error('Error al crear repuesto', err);
          this.showError('Error al crear el repuesto');
        },
      });
    }
  }

  onCancel(): void {
    this.router.navigate(['/repuestos']);
  }

  private showSuccess(mensaje: string): void {
    alert(mensaje);
  }

  private showError(mensaje: string): void {
    alert(mensaje);
  }
}