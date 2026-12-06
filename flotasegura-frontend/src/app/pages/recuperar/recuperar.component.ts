import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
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

  readonly cargando = signal(false);
  readonly mensaje = signal<string | null>(null);
  readonly error = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
  });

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
