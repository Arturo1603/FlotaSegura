import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <div class="estado">
      <div class="codigo">404</div>
      <span class="material-symbols-outlined icono">explore_off</span>
      <h1 class="titulo">Página no encontrada</h1>
      <p class="descripcion">
        La página que buscas no existe o fue movida a otra dirección.
      </p>
      <a class="btn btn-primary" routerLink="/dashboard">Volver al dashboard</a>
    </div>
  `,
  styles: [
    `
      :host {
        display: block;
        min-height: 100vh;
        background: var(--color-fondo);
      }

      .estado {
        min-height: 100vh;
        display: flex;
        flex-direction: column;
        align-items: center;
        justify-content: center;
        gap: 10px;
        padding: 24px;
        text-align: center;
      }

      .codigo {
        font-size: 72px;
        font-weight: 700;
        line-height: 1;
        color: var(--color-borde-input);
      }

      .icono {
        font-size: 44px;
        color: var(--color-primario);
      }

      .titulo {
        font-size: 24px;
        font-weight: 700;
      }

      .descripcion {
        max-width: 420px;
        color: var(--color-texto-secundario);
      }

      .btn {
        margin-top: 12px;
      }
    `,
  ],
})
export class NotFoundComponent {}
