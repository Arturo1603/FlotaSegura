import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Alerta,
  Dashboard,
  LoginResponse,
  MensajeResponse,
  OrdenTrabajo,
  Repuesto,
  RepuestoRequest,
  MovimientoInventario,
  MovimientoInventarioRequest,
  ReporteFalla,
  Vehiculo,
} from './models';

type Parametros = Record<string, string | number | boolean>;

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/v1';

  get<T>(path: string, params?: Parametros): Observable<T> {
    let httpParams = new HttpParams();
    if (params) {
      for (const [clave, valor] of Object.entries(params)) {
        httpParams = httpParams.set(clave, String(valor));
      }
    }
    return this.http.get<T>(`${this.baseUrl}${path}`, { params: httpParams });
  }

  post<T>(path: string, body: unknown): Observable<T> {
    return this.http.post<T>(`${this.baseUrl}${path}`, body);
  }

  put<T>(path: string, body: unknown): Observable<T> {
    return this.http.put<T>(`${this.baseUrl}${path}`, body);
  }

  patch<T>(path: string, body: unknown): Observable<T> {
    return this.http.patch<T>(`${this.baseUrl}${path}`, body);
  }

  del<T>(path: string): Observable<T> {
    return this.http.delete<T>(`${this.baseUrl}${path}`);
  }

  login(email: string, password: string): Observable<LoginResponse> {
    return this.post<LoginResponse>('/auth/login', { email, password });
  }

  recuperar(email: string): Observable<MensajeResponse> {
    return this.post<MensajeResponse>('/auth/recuperar', { email });
  }

  dashboard(): Observable<Dashboard> {
    return this.get<Dashboard>('/dashboard');
  }

  alertas(atendida?: boolean): Observable<Alerta[]> {
    return this.get<Alerta[]>(
      '/alertas',
      atendida === undefined ? undefined : { atendida },
    );
  }

  ordenes(): Observable<OrdenTrabajo[]> {
    return this.get<OrdenTrabajo[]>('/ordenes');
  }

  createRepuesto(repuesto: RepuestoRequest): Observable<Repuesto> {
    return this.post<Repuesto>('/repuestos', repuesto);
  }

  updateRepuesto(id: number, repuesto: RepuestoRequest): Observable<Repuesto> {
    return this.put<Repuesto>(`/repuestos/${id}`, repuesto);
  }

  createMovimiento(repuestoId: number, movimiento: MovimientoInventarioRequest): Observable<MovimientoInventario> {
    return this.post<MovimientoInventario>(`/repuestos/${repuestoId}/movimientos`, movimiento);
  }

  getKardex(repuestoId: number): Observable<MovimientoInventario[]> {
    return this.get<MovimientoInventario[]>(`/repuestos/${repuestoId}/movimientos`);
  }

  getVehiculosFiltrados(): Observable<Vehiculo[]> {
    return this.get<Vehiculo[]>('/vehiculos');
  }

  getFallasConductor(conductorId: string): Observable<ReporteFalla[]> {
    return this.get<ReporteFalla[]>('/fallas', { conductorId });
  }

  getOrdenesMecanico(mecanicoId: string): Observable<OrdenTrabajo[]> {
    return this.get<OrdenTrabajo[]>('/ordenes', { mecanicoId });
  }
}
