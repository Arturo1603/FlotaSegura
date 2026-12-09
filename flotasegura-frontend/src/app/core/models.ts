export interface Rol {
  id: number;
  nombre: string;
  descripcion: string | null;
}

export interface Usuario {
  id: number;
  nombres: string;
  apellidos: string;
  email: string;
  nroLicencia: string | null;
  activo: boolean;
  fechaCreacion: string | null;
  rolId: number;
  rolNombre: string;
}

export interface Vehiculo {
  id: number;
  placa: string;
  marca: string;
  modelo: string;
  anio: number | null;
  tipo: string;
  kmActual: number;
  estado: string;
  conductorId: number | null;
  conductorNombre: string | null;
}

export interface VehiculoRequest {
  conductorId: number | null;
  placa: string;
  marca: string;
  modelo: string;
  anio: number | null;
  tipo: string;
  kmActual: number;
  estado: string | null;
}

export interface Conductor {
  id: number;
  nombre: string;
}

export interface DocumentoVehicular {
  id: number;
  vehiculoId: number;
  tipo: string;
  numero: string | null;
  fechaEmision: string | null;
  fechaVencimiento: string | null;
  archivoUrl: string | null;
}

export interface LecturaKilometraje {
  id: number;
  vehiculoId: number;
  usuarioId: number;
  kilometraje: number;
  fechaLectura: string;
}

export interface LecturaKilometrajeRequest {
  kilometraje: number;
}

export interface PlanMantenimiento {
  id: number;
  nombre: string;
  tipoVehiculo: string | null;
  intervaloKm: number | null;
  intervaloDias: number | null;
  toleranciaKm: number | null;
  activo: boolean;
}

export interface ProgramacionMantenimiento {
  id: number;
  vehiculoId: number;
  vehiculoPlaca: string;
  planId: number;
  planNombre: string;
  ultimoKm: number | null;
  ultimaFecha: string | null;
  proximoKm: number | null;
  proximaFecha: string | null;
  estado: string;
}

export interface ReporteFalla {
  id: number;
  vehiculoId: number;
  vehiculoPlaca: string;
  conductorId: number;
  conductorNombre: string;
  descripcion: string;
  severidad: string;
  fotoUrl: string | null;
  fechaReporte: string;
  estado: string;
}

export interface OrdenTrabajo {
  id: number;
  vehiculoId: number;
  vehiculoPlaca: string;
  programacionId: number | null;
  reporteId: number | null;
  mecanicoId: number;
  mecanicoNombre: string;
  codigo: string;
  tipo: string;
  estado: string;
  kmIngreso: number | null;
  costoManoObra: number | null;
  costoTotal: number | null;
  fechaApertura: string;
  fechaCierre: string | null;
}

export interface HistorialEstadoOrden {
  id: number;
  ordenId: number;
  usuarioId: number;
  usuarioNombre: string;
  estadoAnterior: string | null;
  estadoNuevo: string;
  comentario: string | null;
  fecha: string;
}

export interface DetalleOrdenRepuesto {
  id: number;
  ordenId: number;
  repuestoId: number;
  repuestoNombre: string;
  cantidad: number;
  costoUnitario: number;
  subtotal: number;
}

export interface Repuesto {
  id: number;
  codigo: string;
  nombre: string;
  unidadMedida: string | null;
  stockActual: number;
  stockMinimo: number;
  costoUnitario: number;
  stockBajo: boolean;
}

export interface MovimientoInventario {
  id: number;
  repuestoId: number;
  repuestoNombre: string;
  usuarioId: number;
  usuarioNombre: string;
  tipo: string;
  cantidad: number;
  motivo: string | null;
  fecha: string;
  saldo: number | null;
}

export interface Alerta {
  id: number;
  vehiculoId: number;
  vehiculoPlaca: string;
  tipo: string;
  nivel: string;
  mensaje: string;
  fechaGeneracion: string;
  atendida: boolean;
}

export interface CostoPorKmVehiculo {
  placa: string;
  costoTotal: number;
  kmRecorridos: number;
  costoPorKm: number;
  ordenes: number;
}

export interface Dashboard {
  totalVehiculos: number;
  ordenesAbiertas: number;
  alertasPendientes: number;
  fallasAbiertas: number;
  repuestosBajoStock: number;
  /** HU16: indicadores del periodo [desde, hasta] (AAAA-MM-DD). */
  desde: string;
  hasta: string;
  /** null cuando no hay datos en el periodo. */
  disponibilidadFlota: number | null;
  cumplimientoPreventivo: number | null;
  costoMantenimiento: number;
  tiempoPromedioTallerDias: number;
  ordenesPreventivas: number;
  ordenesCorrectivas: number;
  topCostoPorKm: CostoPorKmVehiculo[];
}

export interface UsuarioSesion {
  id: number;
  nombres: string;
  apellidos: string;
  email: string;
  rol: string;
  nroLicencia: string | null;
}

export interface LoginResponse {
  token: string;
  tokenType: string;
  expiresIn: number;
  usuario: UsuarioSesion;
}

export interface MensajeResponse {
  mensaje: string;
}

export interface Sesion {
  token: string;
  tokenType: string;
  usuario: UsuarioSesion;
}

export interface RepuestoRequest {
  codigo: string;
  nombre: string;
  unidadMedida: string;
  stockMinimo: number;
  costoUnitario: number;
  stockActual: number;
}

export interface MovimientoInventarioRequest {
  tipo: string;
  cantidad: number;
  motivo: string;
}

export interface UsuarioRequest {
  rolId: number;
  nombres: string;
  apellidos: string;
  email: string;
  /** Obligatoria al crear; al editar, null conserva la contraseña actual (HU02). */
  password: string | null;
  nroLicencia: string | null;
  activo: boolean;
}

export interface RolRequest {
  nombre: string;
  descripcion: string;
}

export interface DocumentoVehicularRequest {
  tipo: string;
  numero: string;
  fechaEmision: string;
  fechaVencimiento: string | null;
  archivo: File;
}

export interface PlanMantenimientoRequest {
  nombre: string;
  tipoVehiculo: string | null;
  intervaloKm: number | null;
  intervaloDias: number | null;
  toleranciaKm: number | null;
  activo: boolean;
}

export interface ProgramacionMantenimientoRequest {
  vehiculoId: number;
  planId: number;
  ultimoKm: number | null;
  ultimaFecha: string | null;
  proximoKm: number | null;
  proximaFecha: string | null;
  estado: string;
}

export interface AlertaRequest {
  vehiculoId: number;
  tipo: string;
  nivel: string;
  mensaje: string;
}

export interface ReporteFallaRequest {
  vehiculoId: number;
  conductorId: number;
  descripcion: string;
  severidad: string;
  fotoUrl: string | null;
  estado: string;
}

export interface PerfilRequest {
  usuarioId: number;
  nombres: string;
  apellidos: string;
  email: string;
  nroLicencia: string | null;
}

export interface CambioPasswordRequest {
  usuarioId: number;
  passwordActual: string;
  passwordNueva: string;
}
