import { Component, computed, inject } from '@angular/core';
import { ActivatedRoute, RouterLink } from '@angular/router';

@Component({
  selector: 'app-placeholder',
  imports: [RouterLink],
  template: `
    <section class="card">
      <div class="empty-state">
        <span class="material-symbols-outlined">construction</span>
        <h2 class="card-title">{{ titulo() }}</h2>
        <p>Este módulo está en construcción y estará disponible próximamente.</p>
        <a class="btn btn-primary" routerLink="/dashboard">Volver al dashboard</a>
      </div>
    </section>
  `,
  styles: [
    `
      :host {
        display: block;
      }

      .empty-state {
        gap: 14px;
      }

      .empty-state .card-title {
        font-size: 18px;
      }

      @media (min-width: 900px) {
        .card {
          padding: 12px 20px 28px;
        }
      }
    `,
  ],
})
export class PlaceholderComponent {
  private readonly route = inject(ActivatedRoute);
  readonly titulo = computed(
    () => (this.route.snapshot.data['title'] as string | undefined) ?? 'Módulo',
  );
}
