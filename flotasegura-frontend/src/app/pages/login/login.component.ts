import { Component, inject, signal } from '@angular/core';
import {
  FormBuilder,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../../core/auth.service';

@Component({
  selector: 'app-login',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './login.component.html',
  styleUrl: './login.component.css',
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  readonly cargando = signal(false);
  readonly error = signal<string | null>(null);

  readonly formulario = this.fb.nonNullable.group({
    email: ['', [Validators.required, Validators.email]],
    password: ['', [Validators.required]],
  });

  ingresar(): void {
    if (this.formulario.invalid) {
      this.formulario.markAllAsTouched();
      return;
    }

    this.cargando.set(true);
    this.error.set(null);
    const { email, password } = this.formulario.getRawValue();

    this.auth.login(email, password).subscribe({
      next: () => {
        this.cargando.set(false);
        void this.router.navigate(['/dashboard']);
      },
      error: (error: unknown) => {
        this.cargando.set(false);
        if (error instanceof HttpErrorResponse && error.status === 423) {
          this.error.set(error.error?.mensaje ?? 'Cuenta bloqueada temporalmente por intentos fallidos.');
        } else if (error instanceof HttpErrorResponse && error.status === 401) {
          this.error.set('Correo o contraseña incorrectos. Verifica tus datos e inténtalo de nuevo.');
        } else if (error instanceof HttpErrorResponse && error.status === 0) {
          this.error.set('No se pudo conectar con el servidor. Inténtalo más tarde.');
        } else {
          this.error.set('Ocurrió un error al iniciar sesión. Inténtalo de nuevo.');
        }
      },
    });
  }
}
