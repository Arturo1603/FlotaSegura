import { Injectable, inject } from '@angular/core';
import { ApiService } from './api.service';
import { Repuesto, RepuestoRequest } from './models';
import { MovimientoInventario, MovimientoInventarioRequest } from './models';
import { Observable } from 'rxjs';
import { map } from 'rxjs';

@Injectable({ providedIn: 'root' })
export class RepuestoService {
  private readonly api = inject(ApiService);

  list(): Observable<Repuesto[]> {
    return this.api.get<Repuesto[]>('/repuestos');
  }

  getById(id: number): Observable<Repuesto> {
    return this.api.get<Repuesto>(`/repuestos/${id}`);
  }

  create(repuesto: RepuestoRequest): Observable<Repuesto> {
    return this.api.createRepuesto(repuesto).pipe(map((res) => res));
  }

  update(id: number, repuesto: RepuestoRequest): Observable<Repuesto> {
    return this.api.updateRepuesto(id, repuesto).pipe(map((res) => res));
  }

  getKardex(repuestoId: number): Observable<MovimientoInventario[]> {
    return this.api.getKardex(repuestoId);
  }

  createMovimiento(repuestoId: number, movimiento: MovimientoInventarioRequest): Observable<MovimientoInventario> {
    return this.api.createMovimiento(repuestoId, movimiento);
  }
}