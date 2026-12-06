import { Injectable, inject, signal } from '@angular/core';
import { catchError, of } from 'rxjs';
import { ApiService } from './api.service';
import { Alerta } from './models';

@Injectable({ providedIn: 'root' })
export class AlertService {
  private readonly api = inject(ApiService);

  readonly pendientes = signal<number>(0);
  readonly alertas = signal<Alerta[]>([]);

  refresh(): void {
    this.api
      .alertas(false)
      .pipe(catchError(() => of([] as Alerta[])))
      .subscribe((alertas) => {
        this.alertas.set(alertas);
        this.pendientes.set(alertas.length);
      });
  }
}
