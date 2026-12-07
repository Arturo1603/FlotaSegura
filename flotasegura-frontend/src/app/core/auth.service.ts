import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { ApiService } from './api.service';
import { LoginResponse, Sesion, UsuarioSesion } from './models';

const SESSION_KEY = 'flotasegura.session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);

  readonly usuario = signal<UsuarioSesion | null>(null);
  readonly token = signal<string | null>(null);
  readonly sesion = signal<Sesion | null>(null);

  readonly isLoggedIn = computed(() => this.token() !== null);
  readonly rol = computed(() => this.usuario()?.rol ?? null);
  readonly nombreCompleto = computed(() => {
    const usuario = this.usuario();
    return usuario ? `${usuario.nombres} ${usuario.apellidos}` : '';
  });
  readonly iniciales = computed(() => {
    const usuario = this.usuario();
    if (!usuario) {
      return '';
    }
    return `${usuario.nombres.charAt(0)}${usuario.apellidos.charAt(0)}`.toUpperCase();
  });

  constructor() {
    this.restore();
  }

  login(email: string, password: string): Observable<LoginResponse> {
    return this.api.login(email, password).pipe(
      tap((respuesta) => {
        const sesion: Sesion = {
          token: respuesta.token,
          tokenType: respuesta.tokenType,
          usuario: respuesta.usuario,
        };
        localStorage.setItem(SESSION_KEY, JSON.stringify(sesion));
        this.aplicarSesion(sesion);
      }),
    );
  }

  updateUsuario(usuario: UsuarioSesion): void {
    const actual = this.sesion();
    if (!actual) {
      return;
    }
    const actualizada: Sesion = { ...actual, usuario };
    localStorage.setItem(SESSION_KEY, JSON.stringify(actualizada));
    this.aplicarSesion(actualizada);
  }

  logout(): void {
    localStorage.removeItem(SESSION_KEY);
    this.usuario.set(null);
    this.token.set(null);
    this.sesion.set(null);
    void this.router.navigate(['/login']);
  }

  restore(): void {
    const guardada = localStorage.getItem(SESSION_KEY);
    if (!guardada) {
      return;
    }
    try {
      const sesion = JSON.parse(guardada) as Sesion;
      if (sesion?.token && sesion?.usuario) {
        this.aplicarSesion(sesion);
        return;
      }
    } catch {
      // Sesión corrupta: se descarta.
    }
    localStorage.removeItem(SESSION_KEY);
  }

  isAdmin(): boolean {
    return this.rol() === 'Administrador';
  }

  hasAnyRole(...roles: string[]): boolean {
    const actual = this.rol();
    return actual !== null && roles.includes(actual);
  }

  private aplicarSesion(sesion: Sesion): void {
    this.sesion.set(sesion);
    this.token.set(sesion.token);
    this.usuario.set(sesion.usuario);
  }
}
