import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { ApiService } from '../../core/api.service';

@Component({
  selector: 'app-recuperar',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './recuperar.component.html',
  styleUrl: './recuperar.component.css',
})
export class RecuperarComponent {
  private readonly fb = inject(FormBuilder);
  private readonly api = inject(ApiService);
  private readonly route = inject(ActivatedRoute);

  /** Token recibido por correo (?token=...). Si existe, se muestra el formulario de nueva contraseña. */
  readonly token = signal<string | null>(this.route.snapshot.queryParamMap.get('token'));

  readonly cargando = signal(false);
  readonly mensaje = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
  });

  readonly formularioClave = this.fb.nonNullable.group({
    passwordNueva: ['', [Validators.required, Validators.minLength(8), Validators.pattern(/^(?=.*[A-Za-z])(?=.*\d).+$/)]],
  });

  restablecer(): void {
    const token = this.token();
    if (!token || this.formularioClave.invalid) {
      this.formularioClave.markAllAsTouched();
      return;
    }
    this.cargando.set(true);
    this.mensaje.set(null);
    this.error.set(null);
    this.api.restablecer(token, this.formularioClave.getRawValue().passwordNueva).subscribe({
      next: (respuesta) => {
        this.cargando.set(false);
        this.mensaje.set(respuesta.mensaje);
        this.formularioClave.disable();
      },
      error: (error: unknown) => {
        this.cargando.set(false);
        this.error.set(error instanceof HttpErrorResponse && error.error?.mensaje
          ? error.error.mensaje
          : 'No se pudo restablecer la contraseña. Solicita un nuevo enlace.');
      },
    });
  }

  recuperar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    this.cargando.set(true);
    this.mensaje.set(null);
    this.error.set(null);

    this.api.recuperar(this.formulario.getRawValue().email).subscribe({
      next: (respuesta) => {
        this.cargando.set(false);
        this.mensaje.set(respuesta.mensaje);
      },
      error: (error: unknown) => {
        this.cargando.set(false);
        if (error instanceof HttpErrorResponse && error.status === 0) {
          this.error.set('No se pudo conectar con el servidor. Inténtalo más tarde.');
        } else {
          this.error.set('No se pudo procesar la solicitud. Inténtalo de nuevo.');
        }
      },
    });
  }
}
