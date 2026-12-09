import { Routes } from '@angular/router';
import { authGuard, guestGuard } from './core/auth.guard';
import { roleGuard } from './core/role.guard';

const ROLES_TODOS = ['Administrador', 'Jefe de Flota', 'Mecánico', 'Conductor'];
const ROLES_GESTION = ['Administrador', 'Jefe de Flota'];
const ROLES_ADMIN = ['Administrador'];
const ROLES_MANTENIMIENTO = ['Administrador', 'Jefe de Flota', 'Mecánico'];
const ROLES_CONDUCTOR = ['Conductor'];

export const routes: Routes = [
  {
    path: 'login',
    canActivate: [guestGuard],
    loadComponent: () => import('./pages/login/login.component').then((m) => m.LoginComponent),
  },
  {
    path: 'recuperar',
    canActivate: [guestGuard],
    loadComponent: () =>
      import('./pages/recuperar/recuperar.component').then((m) => m.RecuperarComponent),
  },
  {
    path: '403',
    loadComponent: () =>
      import('./pages/forbidden/forbidden.component').then((m) => m.ForbiddenComponent),
  },
  {
    path: '404',
    loadComponent: () =>
      import('./pages/not-found/not-found.component').then((m) => m.NotFoundComponent),
  },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./layout/layout.component').then((m) => m.LayoutComponent),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        data: { title: 'Dashboard', roles: ROLES_TODOS },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/dashboard/dashboard.component').then((m) => m.DashboardComponent),
      },
      {
        path: 'inicio',
        data: { title: 'Inicio', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () => import('./mecanico/inicio.component').then((m) => m.InicioComponent),
      },
      {
        path: 'usuarios',
        data: { title: 'Usuarios', roles: ROLES_ADMIN },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/usuarios/usuario-list.component').then((m) => m.UsuarioListComponent),
      },
      {
        path: 'roles',
        data: { title: 'Roles', roles: ROLES_ADMIN },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/roles/rol-list.component').then((m) => m.RolListComponent),
      },
      {
        path: 'vehiculos',
        data: { title: 'Vehículos', roles: ROLES_GESTION },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./vehiculos/vehiculo-list.component').then((m) => m.VehiculoListComponent),
      },
      {
        path: 'vehiculos/nuevo',
        data: { title: 'Nuevo vehículo', roles: ROLES_GESTION },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./vehiculos/formulario-vehiculo.component').then(
            (m) => m.FormularioVehiculoComponent,
          ),
      },
      {
        path: 'vehiculos/:id/editar',
        data: { title: 'Editar vehículo', roles: ROLES_GESTION },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./vehiculos/formulario-vehiculo.component').then(
            (m) => m.FormularioVehiculoComponent,
          ),
      },
      {
        path: 'kilometraje',
        data: { title: 'Registrar kilometraje', roles: ROLES_CONDUCTOR },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./vehiculos/kilometraje.component').then((m) => m.KilometrajeComponent),
      },
      {
        path: 'documentos',
        data: { title: 'Documentos', roles: ROLES_GESTION },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/documentos/documento-list.component').then(
            (m) => m.DocumentoListComponent,
          ),
      },
      {
        path: 'planes',
        data: { title: 'Planes de mantenimiento', roles: ROLES_GESTION },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/planes/plan-list.component').then((m) => m.PlanListComponent),
      },
      {
        path: 'programaciones',
        data: { title: 'Programaciones', roles: ROLES_GESTION },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/programaciones/programacion-list.component').then(
            (m) => m.ProgramacionListComponent,
          ),
      },
      {
        path: 'ordenes',
        data: { title: 'Órdenes', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./orden/orden-list.component').then((m) => m.OrdenListComponent),
      },
      {
        path: 'ordenes/nuevo',
        data: { title: 'Nueva orden', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./orden/nueva-orden.component').then((m) => m.NuevaOrdenComponent),
      },
      {
        path: 'ordenes/:id',
        data: { title: 'Detalle de orden', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./orden/orden-detalle.component').then((m) => m.OrdenDetalleComponent),
      },
      {
        path: 'repuestos',
        data: { title: 'Repuestos', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./repuesto/repuesto-list.component').then((m) => m.RepListComponent),
      },
      {
        path: 'repuestos/nuevo',
        data: { title: 'Nuevo repuesto', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./repuesto/formulario-repuesto.component').then(
            (m) => m.FormularioRepuestoComponent,
          ),
      },
      {
        path: 'repuestos/:id/kardex',
        data: { title: 'Kardex', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./repuesto/kardex-repuesto.component').then((m) => m.KardexRepuestoComponent),
      },
      {
        path: 'repuestos/:id/movimientos',
        data: { title: 'Movimientos', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./repuesto/movimientos-repuesto.component').then(
            (m) => m.MovimientosRepuestoComponent,
          ),
      },
      {
        path: 'alertas',
        data: { title: 'Alertas', roles: ROLES_MANTENIMIENTO },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/alertas/alerta-list.component').then((m) => m.AlertaListComponent),
      },
      {
        path: 'perfil',
        data: { title: 'Mi perfil', roles: ROLES_TODOS },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./pages/perfil/perfil.component').then((m) => m.PerfilComponent),
      },
      {
        path: 'mis-reportes',
        data: { title: 'Mis reportes', roles: ROLES_CONDUCTOR },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./conductore/mis-reportes.component').then((m) => m.MisReportesComponent),
      },
      {
        path: 'reportar-falla',
        data: { title: 'Reportar falla', roles: ROLES_CONDUCTOR },
        canActivate: [roleGuard],
        loadComponent: () =>
          import('./conductore/reportar-falla.component').then((m) => m.ReportarFallaComponent),
      },
    ],
  },
  {
    path: '**',
    loadComponent: () =>
      import('./pages/not-found/not-found.component').then((m) => m.NotFoundComponent),
  },
];
