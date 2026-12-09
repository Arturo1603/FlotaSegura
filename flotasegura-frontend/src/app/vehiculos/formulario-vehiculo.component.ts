import { Component, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { ApiService } from '../core/api.service';
import { Conductor, VehiculoRequest } from '../core/models';

@Component({
  selector: 'app-formulario-vehiculo',
  imports: [ReactiveFormsModule, RouterLink],
  template: `
    <section class="card">
      <h2 class="card-title">
        {{ vehiculoId === null ? 'Nuevo vehículo' : 'Editar vehículo' }}
      </h2>

      @if (error()) {
        <div class="alert-error">{{ error() }}</div>
      }

      @if (cargando()) {
        <p>Cargando información...</p>
      } @else if (!errorCarga()) {
        <form [formGroup]="form" (ngSubmit)="guardar()" class="formulario">
          <div class="campo">
            <label class="label" for="placa">Placa</label>
            <input class="input" id="placa" formControlName="placa" placeholder="ABC-123" />
            @if (form.controls.placa.touched && form.controls.placa.invalid) {
              <div class="field-error">Ingresa una placa válida de máximo 10 caracteres.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="marca">Marca</label>
            <input class="input" id="marca" formControlName="marca" />
            @if (form.controls.marca.touched && form.controls.marca.invalid) {
              <div class="field-error">Ingresa una marca de máximo 40 caracteres.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="modelo">Modelo</label>
            <input class="input" id="modelo" formControlName="modelo" />
            @if (form.controls.modelo.touched && form.controls.modelo.invalid) {
              <div class="field-error">Ingresa un modelo de máximo 40 caracteres.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="anio">Año de fabricación</label>
            <input
              class="input"
              id="anio"
              type="number"
              [max]="anioActual"
              formControlName="anio"
            />
            @if (form.controls.anio.touched && form.controls.anio.invalid) {
              <div class="field-error">El año debe ser entero y no superar el año actual.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="tipo">Tipo de vehículo</label>
            <input class="input" id="tipo" formControlName="tipo" placeholder="Ej. Camioneta" />
            @if (form.controls.tipo.touched && form.controls.tipo.invalid) {
              <div class="field-error">Ingresa un tipo de vehículo de máximo 20 caracteres.</div>
            }
          </div>

          <div class="campo">
            <label class="label" for="kmActual">Kilometraje</label>
            <input
              class="input"
              id="kmActual"
              type="number"
              min="0"
              step="1"
              formControlName="kmActual"
            />
            @if (form.controls.kmActual.touched && form.controls.kmActual.invalid) {
              <div class="field-error">
                El kilometraje debe ser un número entero mayor o igual a cero.
              </div>
            }
          </div>

          <div class="campo">
            <label class="label" for="conductorId">Conductor</label>
            <select class="input" id="conductorId" formControlName="conductorId">
              <option [ngValue]="null">Sin asignar</option>

              @for (conductor of conductores(); track conductor.id) {
                <option [ngValue]="conductor.id">
                  {{ conductor.nombre }}
                </option>
              }
            </select>
          </div>

          <div class="acciones">
            <button type="submit" class="btn btn-primary" [disabled]="guardando()">
              {{ guardando() ? 'Guardando...' : 'Guardar vehículo' }}
            </button>

            <a class="btn btn-secondary" routerLink="/vehiculos"> Cancelar </a>

            @if (vehiculoId !== null) {
              <a
                class="btn btn-secondary"
                routerLink="/documentos"
                [queryParams]="{ vehiculoId: vehiculoId }"
              >
                <span class="material-symbols-outlined">description</span>
                Documentos
              </a>
            }
          </div>
        </form>
      } @else {
        <a class="btn btn-secondary" routerLink="/vehiculos"> Volver al listado </a>
      }
    </section>
  `,
  styles: [
    `
      .formulario {
        display: grid;
        grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
        gap: 16px;
        margin-top: 20px;
      }

      .acciones {
        grid-column: 1 / -1;
        display: flex;
        gap: 8px;
        margin-top: 16px;
      }

      .acciones a,
      .acciones a:hover {
        text-decoration: none;
      }
    `,
  ],
})
export class FormularioVehiculoComponent {
  private readonly apiService = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  private readonly route = inject(ActivatedRoute);

  readonly anioActual = new Date().getFullYear();

  readonly vehiculoId = this.route.snapshot.paramMap.has('id')
    ? Number(this.route.snapshot.paramMap.get('id'))
    : null;

  readonly conductores = signal<Conductor[]>([]);
  readonly cargando = signal(true);
  readonly guardando = signal(false);
  readonly error = signal<string | null>(null);
  readonly errorCarga = signal(false);

  readonly form = this.fb.nonNullable.group({
    placa: ['', [Validators.required, Validators.maxLength(10), Validators.pattern(/\S/)]],
    marca: ['', [Validators.required, Validators.maxLength(40), Validators.pattern(/\S/)]],
    modelo: ['', [Validators.required, Validators.maxLength(40), Validators.pattern(/\S/)]],
    anio: this.fb.control<number | null>(null, [
      Validators.max(this.anioActual),
      Validators.pattern(/^-?\d+$/),
    ]),
    tipo: ['', [Validators.required, Validators.maxLength(20), Validators.pattern(/\S/)]],
    kmActual: [
      0,
      [
        Validators.required,
        Validators.min(0),
        Validators.max(2147483647),
        Validators.pattern(/^\d+$/),
      ],
    ],
    conductorId: this.fb.control<number | null>(null),
  });

  constructor() {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);
    this.errorCarga.set(false);

    forkJoin({
      conductores: this.apiService.getConductores(),
      vehiculo: this.vehiculoId === null ? of(null) : this.apiService.getVehiculo(this.vehiculoId),
    }).subscribe({
      next: ({ conductores, vehiculo }) => {
        this.conductores.set(conductores);

        if (vehiculo) {
          this.form.patchValue({
            placa: vehiculo.placa,
            marca: vehiculo.marca,
            modelo: vehiculo.modelo,
            anio: vehiculo.anio,
            tipo: vehiculo.tipo,
            kmActual: vehiculo.kmActual,
            conductorId: vehiculo.conductorId,
          });

          this.form.controls.kmActual.disable();
        }

        this.cargando.set(false);
      },
      error: (err: unknown) => {
        this.error.set(this.extraerMensaje(err, 'No se pudo cargar la información del vehículo.'));
        this.errorCarga.set(true);
        this.cargando.set(false);
      },
    });
  }

  guardar(): void {
    if (this.cargando() || this.guardando() || this.errorCarga()) {
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const valores = this.form.getRawValue();

    const body: VehiculoRequest = {
      conductorId: valores.conductorId,
      placa: valores.placa.trim().toUpperCase(),
      marca: valores.marca.trim(),
      modelo: valores.modelo.trim(),
      anio: valores.anio,
      tipo: valores.tipo.trim(),
      kmActual: valores.kmActual,
      estado: null,
    };

    this.guardando.set(true);
    this.error.set(null);

    const peticion =
      this.vehiculoId === null
        ? this.apiService.createVehiculo(body)
        : this.apiService.updateVehiculo(this.vehiculoId, body);

    peticion.subscribe({
      next: () => {
        this.guardando.set(false);
        void this.router.navigate(['/vehiculos']);
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.error.set(this.extraerMensaje(err, 'No se pudo guardar el vehículo.'));
      },
    });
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
