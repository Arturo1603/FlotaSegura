import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams, HttpResponse } from '@angular/common/http';
import { Observable } from 'rxjs';
import {
  Alerta,
  CambioPasswordRequest,
  Dashboard,
  DocumentoVehicular,
  DocumentoVehicularRequest,
  LoginResponse,
  MensajeResponse,
  OrdenTrabajo,
  PerfilRequest,
  PlanMantenimiento,
  PlanMantenimientoRequest,
  ProgramacionMantenimiento,
  ProgramacionMantenimientoRequest,
  ReporteFalla,
  ReporteFallaRequest,
  Repuesto,
  RepuestoRequest,
  MovimientoInventario,
  MovimientoInventarioRequest,
  Rol,
  RolRequest,
  Usuario,
  UsuarioRequest,
  Vehiculo,
  Conductor,
  VehiculoRequest,
  LecturaKilometraje,
  LecturaKilometrajeRequest,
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

  restablecer(token: string, passwordNueva: string): Observable<MensajeResponse> {
    return this.post<MensajeResponse>('/auth/restablecer', { token, passwordNueva });
  }

  /** HU16: sin fechas, el backend usa el mes en curso. */
  dashboard(desde?: string, hasta?: string): Observable<Dashboard> {
    const params: Record<string, string> = {};
    if (desde) {
      params['desde'] = desde;
    }
    if (hasta) {
      params['hasta'] = hasta;
    }
    return this.get<Dashboard>('/dashboard', params);
  }

  alertas(atendida?: boolean): Observable<Alerta[]> {
    return this.get<Alerta[]>('/alertas', atendida === undefined ? undefined : { atendida });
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

  createMovimiento(
    repuestoId: number,
    movimiento: MovimientoInventarioRequest,
  ): Observable<MovimientoInventario> {
    return this.post<MovimientoInventario>(`/repuestos/${repuestoId}/movimientos`, movimiento);
  }

  getKardex(repuestoId: number): Observable<MovimientoInventario[]> {
    return this.get<MovimientoInventario[]>(`/repuestos/${repuestoId}/movimientos`);
  }

  getVehiculosFiltrados(tipo?: string, estado?: string): Observable<Vehiculo[]> {
    const params: Parametros = {};

    if (tipo) {
      params['tipo'] = tipo;
    }

    if (estado) {
      params['estado'] = estado;
    }

    return this.get<Vehiculo[]>('/vehiculos', params);
  }

  getVehiculo(id: number): Observable<Vehiculo> {
    return this.get<Vehiculo>(`/vehiculos/${id}`);
  }

  createVehiculo(body: VehiculoRequest): Observable<Vehiculo> {
    return this.post<Vehiculo>('/vehiculos', body);
  }

  updateVehiculo(id: number, body: VehiculoRequest): Observable<Vehiculo> {
    return this.put<Vehiculo>(`/vehiculos/${id}`, body);
  }

  getConductores(): Observable<Conductor[]> {
    return this.get<Conductor[]>('/vehiculos/conductores');
  }

  getMisVehiculos(): Observable<Vehiculo[]> {
    return this.get<Vehiculo[]>('/vehiculos/mis-vehiculos');
  }

  getKilometrajes(vehiculoId: number): Observable<LecturaKilometraje[]> {
    return this.get<LecturaKilometraje[]>(`/vehiculos/${vehiculoId}/kilometraje`);
  }

  registrarKilometraje(
    vehiculoId: number,
    body: LecturaKilometrajeRequest,
  ): Observable<LecturaKilometraje> {
    return this.post<LecturaKilometraje>(`/vehiculos/${vehiculoId}/kilometraje`, body);
  }

  asignarRutaVehiculo(id: number, conductorId: number): Observable<Vehiculo> {
    return this.patch<Vehiculo>(`/vehiculos/${id}/asignar-ruta`, { conductorId });
  }

  registrarSalidaVehiculo(id: number): Observable<Vehiculo> {
    return this.post<Vehiculo>(`/vehiculos/${id}/salida`, {});
  }

  getFallasConductor(conductorId: string): Observable<ReporteFalla[]> {
    return this.get<ReporteFalla[]>('/fallas', { conductorId });
  }

  getOrdenesMecanico(mecanicoId: string): Observable<OrdenTrabajo[]> {
    return this.get<OrdenTrabajo[]>('/ordenes', { mecanicoId });
  }

  getUsuarios(): Observable<Usuario[]> {
    return this.get<Usuario[]>('/usuarios');
  }

  createUsuario(body: UsuarioRequest): Observable<Usuario> {
    return this.post<Usuario>('/usuarios', body);
  }

  /** HU02: editar un usuario (sin contraseña conserva la actual). */
  updateUsuario(id: number, body: UsuarioRequest): Observable<Usuario> {
    return this.put<Usuario>(`/usuarios/${id}`, body);
  }

  /** HU02: activar o desactivar un usuario. */
  cambiarEstadoUsuario(id: number, activo: boolean): Observable<Usuario> {
    return this.patch<Usuario>(`/usuarios/${id}/estado`, { activo });
  }

  getRoles(): Observable<Rol[]> {
    return this.get<Rol[]>('/roles');
  }

  createRol(body: RolRequest): Observable<Rol> {
    return this.post<Rol>('/roles', body);
  }

  getDocumentos(vehiculoId: number): Observable<DocumentoVehicular[]> {
    return this.get<DocumentoVehicular[]>(`/vehiculos/${vehiculoId}/documentos`);
  }

  createDocumento(
    vehiculoId: number,
    body: DocumentoVehicularRequest,
  ): Observable<DocumentoVehicular> {
    const datos = new FormData();

    datos.append('tipo', body.tipo);
    datos.append('numero', body.numero);
    datos.append('fechaEmision', body.fechaEmision);

    if (body.fechaVencimiento) {
      datos.append('fechaVencimiento', body.fechaVencimiento);
    }

    datos.append('archivo', body.archivo);

    return this.post<DocumentoVehicular>(`/vehiculos/${vehiculoId}/documentos`, datos);
  }

  descargarDocumento(vehiculoId: number, documentoId: number): Observable<HttpResponse<Blob>> {
    return this.http.get(
      `${this.baseUrl}/vehiculos/${vehiculoId}/documentos/${documentoId}/archivo`,
      {
        responseType: 'blob',
        observe: 'response',
      },
    );
  }

  getPlanes(): Observable<PlanMantenimiento[]> {
    return this.get<PlanMantenimiento[]>('/planes');
  }

  createPlan(body: PlanMantenimientoRequest): Observable<PlanMantenimiento> {
    return this.post<PlanMantenimiento>('/planes', body);
  }

  updatePlan(id: number, body: PlanMantenimientoRequest): Observable<PlanMantenimiento> {
    return this.put<PlanMantenimiento>(`/planes/${id}`, body);
  }

  cambiarEstadoPlan(id: number, activo: boolean): Observable<PlanMantenimiento> {
    return this.patch<PlanMantenimiento>(`/planes/${id}/estado?activo=${activo}`, {});
  }

  getProgramaciones(): Observable<ProgramacionMantenimiento[]> {
    return this.get<ProgramacionMantenimiento[]>('/programaciones');
  }

  createProgramacion(
    body: ProgramacionMantenimientoRequest,
  ): Observable<ProgramacionMantenimiento> {
    return this.post<ProgramacionMantenimiento>('/programaciones', body);
  }

  getAlertas(atendida?: boolean): Observable<Alerta[]> {
    return this.get<Alerta[]>('/alertas', atendida === undefined ? undefined : { atendida });
  }

  atenderAlerta(id: number): Observable<Alerta> {
    return this.patch<Alerta>(`/alertas/${id}/atender`, {});
  }

  createFalla(body: ReporteFallaRequest): Observable<ReporteFalla> {
    return this.post<ReporteFalla>('/fallas', body);
  }

  getPerfil(id: number): Observable<Usuario> {
    return this.get<Usuario>(`/auth/me/${id}`);
  }

  updatePerfil(body: PerfilRequest): Observable<Usuario> {
    return this.put<Usuario>('/auth/perfil', body);
  }

  cambiarPassword(body: CambioPasswordRequest): Observable<MensajeResponse> {
    return this.put<MensajeResponse>('/auth/password', body);
  }
}
