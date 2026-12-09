import { Component, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../core/api.service';
import { LecturaKilometraje, Vehiculo } from '../core/models';
import { dateTime, km } from '../core/format';

@Component({
  selector: 'app-kilometraje',
  imports: [ReactiveFormsModule],
  template: `
    <section class="card">
      <h2 class="card-title">Registrar kilometraje</h2>

      @if (error()) {
        <div class="alert-error">{{ error() }}</div>
      }

      @if (exito()) {
        <div class="alert-ok">{{ exito() }}</div>
      }

      @if (cargando()) {
        <p>Cargando vehículos...</p>
      } @else if (vehiculos().length === 0 && !error()) {
        <div class="empty-state">
          <span class="material-symbols-outlined">directions_car</span>
          <p>No tienes vehículos asignados.</p>
        </div>
      } @else if (vehiculoSeleccionado(); as vehiculo) {
        <div class="campo">
          <label class="label" for="vehiculo">Vehículo asignado</label>

          <select
            #selectorVehiculo
            class="input"
            id="vehiculo"
            [disabled]="guardando() || cargandoHistorial()"
            (change)="seleccionarVehiculo(+selectorVehiculo.value)"
          >
            @for (v of vehiculos(); track v.id) {
              <option [value]="v.id" [selected]="v.id === vehiculo.id">
                {{ v.placa }} - {{ v.marca }} {{ v.modelo }}
              </option>
            }
          </select>
        </div>

        <div class="kpi kilometraje-actual">
          <span class="kpi-label">Último kilometraje registrado</span>
          <span class="kpi-value">{{ km(vehiculo.kmActual) }}</span>
        </div>

        <form [formGroup]="form" (ngSubmit)="guardar()" class="formulario">
          <div class="campo">
            <label class="label" for="kilometraje"> Nuevo kilometraje </label>

            <input
              class="input"
              id="kilometraje"
              type="number"
              step="1"
              [min]="vehiculo.kmActual"
              formControlName="kilometraje"
            />

            @if (form.controls.kilometraje.touched && form.controls.kilometraje.invalid) {
              <div class="field-error">
                Ingresa un kilometraje entero mayor o igual a
                {{ km(vehiculo.kmActual) }}.
              </div>
            }
          </div>

          <button
            type="submit"
            class="btn btn-primary"
            [disabled]="guardando() || cargandoHistorial()"
          >
            {{ guardando() ? 'Guardando...' : 'Registrar kilometraje' }}
          </button>
        </form>
      }
    </section>

    @if (vehiculoSeleccionado()) {
      <section class="card historial">
        <h2 class="card-title">Historial de kilometraje</h2>

        @if (cargandoHistorial()) {
          <p>Cargando historial...</p>
        } @else if (errorHistorial()) {
          <div class="alert-error">{{ errorHistorial() }}</div>
        } @else if (historial().length === 0) {
          <div class="empty-state">
            <p>No hay lecturas de kilometraje registradas.</p>
          </div>
        } @else {
          <div class="tabla-scroll">
            <table class="table">
              <thead>
                <tr>
                  <th>Fecha y hora</th>
                  <th>Kilometraje</th>
                  <th>Evolución del kilometraje</th>
                </tr>
              </thead>

              <tbody>
                @for (lectura of historial(); track lectura.id) {
                  <tr>
                    <td>{{ dateTime(lectura.fechaLectura) }}</td>
                    <td>{{ km(lectura.kilometraje) }}</td>
                    <td>
                      <div class="barra">
                        <div
                          class="barra-valor"
                          [style.width.%]="(lectura.kilometraje * 100) / maximoHistorial()"
                        ></div>
                      </div>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        }
      </section>
    }
  `,
  styles: [
    `
      .formulario {
        display: flex;
        flex-wrap: wrap;
        align-items: flex-end;
        gap: 12px;
      }

      .formulario .campo {
        flex: 1;
        min-width: 180px;
      }

      .kilometraje-actual {
        margin: 16px 0;
      }

      .historial {
        margin-top: 16px;
      }

      .tabla-scroll {
        overflow-x: auto;
      }

      .barra {
        width: 100%;
        min-width: 100px;
        height: 12px;
        background: var(--color-fondo);
        border-radius: 4px;
        overflow: hidden;
      }

      .barra-valor {
        height: 100%;
        background: #2c73b3;
        border-radius: 4px;
      }
      .alert-ok {
        padding: 12px 14px;
        border: 1px solid #bbf7d0;
        border-radius: var(--radio-control);
        background: #dcfce7;
        color: #166534;
        font-size: 13px;
        font-weight: 500;
        margin-bottom: 16px;
      }
    `,
  ],
})
export class KilometrajeComponent {
  private readonly apiService = inject(ApiService);
  private readonly fb = inject(FormBuilder);

  readonly km = km;
  readonly dateTime = dateTime;

  readonly vehiculos = signal<Vehiculo[]>([]);
  readonly vehiculoId = signal<number | null>(null);
  readonly historial = signal<LecturaKilometraje[]>([]);

  readonly cargando = signal(true);
  readonly cargandoHistorial = signal(false);
  readonly guardando = signal(false);

  readonly error = signal<string | null>(null);
  readonly errorHistorial = signal<string | null>(null);
  readonly exito = signal<string | null>(null);

  readonly vehiculoSeleccionado = computed(() =>
    this.vehiculos().find((v) => v.id === this.vehiculoId()),
  );

  readonly maximoHistorial = computed(() =>
    Math.max(1, ...this.historial().map((l) => l.kilometraje)),
  );

  readonly form = this.fb.nonNullable.group({
    kilometraje: [0, [Validators.required, Validators.min(0)]],
  });

  constructor() {
    this.apiService.getMisVehiculos().subscribe({
      next: (vehiculos) => {
        this.vehiculos.set(vehiculos);
        this.cargando.set(false);

        if (vehiculos.length > 0) {
          this.seleccionarVehiculo(vehiculos[0].id);
        }
      },
      error: (err: unknown) => {
        this.error.set(this.extraerMensaje(err, 'No se pudieron cargar tus vehículos.'));
        this.cargando.set(false);
      },
    });
  }

  seleccionarVehiculo(id: number): void {
    if (this.guardando() || this.cargandoHistorial()) {
      return;
    }

    const vehiculo = this.vehiculos().find((v) => v.id === id);

    if (!vehiculo) {
      return;
    }

    this.vehiculoId.set(id);
    this.error.set(null);
    this.exito.set(null);

    this.prepararFormulario(vehiculo.kmActual);
    this.cargarHistorial(id);
  }

  cargarHistorial(id: number): void {
    this.cargandoHistorial.set(true);
    this.errorHistorial.set(null);
    this.historial.set([]);

    this.apiService.getKilometrajes(id).subscribe({
      next: (lecturas) => {
        this.historial.set(lecturas);
        this.cargandoHistorial.set(false);
      },
      error: (err: unknown) => {
        this.errorHistorial.set(this.extraerMensaje(err, 'No se pudo cargar el historial.'));
        this.cargandoHistorial.set(false);
      },
    });
  }

  guardar(): void {
    const vehiculo = this.vehiculoSeleccionado();

    if (!vehiculo || this.guardando() || this.cargandoHistorial()) {
      return;
    }

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    this.guardando.set(true);
    this.error.set(null);
    this.exito.set(null);

    this.apiService.registrarKilometraje(vehiculo.id, this.form.getRawValue()).subscribe({
      next: (lectura) => {
        this.vehiculos.update((vehiculos) =>
          vehiculos.map((v) =>
            v.id === vehiculo.id ? { ...v, kmActual: lectura.kilometraje } : v,
          ),
        );

        this.prepararFormulario(lectura.kilometraje);

        this.guardando.set(false);
        this.exito.set('Kilometraje registrado correctamente.');

        this.cargarHistorial(vehiculo.id);
      },
      error: (err: unknown) => {
        this.guardando.set(false);
        this.error.set(this.extraerMensaje(err, 'No se pudo registrar el kilometraje.'));
      },
    });
  }

  private prepararFormulario(kilometraje: number): void {
    const control = this.form.controls.kilometraje;

    control.setValidators([
      Validators.required,
      Validators.min(kilometraje),
      Validators.max(2147483647),
      Validators.pattern(/^\d+$/),
    ]);

    control.reset(kilometraje);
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
