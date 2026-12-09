import { Component, computed, inject, signal } from '@angular/core';
import { NavigationEnd, Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { filter } from 'rxjs';
import { AuthService } from '../core/auth.service';
import { AlertService } from '../core/alert.service';

interface MenuItem {
  etiqueta: string;
  icono: string;
  ruta: string;
  roles: string[];
}

const MENU: MenuItem[] = [
  {
    etiqueta: 'Dashboard',
    icono: 'dashboard',
    ruta: '/dashboard',
    roles: ['Administrador', 'Jefe de Flota', 'Mecánico', 'Conductor'],
  },
  {
    etiqueta: 'Usuarios',
    icono: 'group',
    ruta: '/usuarios',
    roles: ['Administrador'],
  },
  {
    etiqueta: 'Roles',
    icono: 'admin_panel_settings',
    ruta: '/roles',
    roles: ['Administrador'],
  },
  {
    etiqueta: 'Vehículos',
    icono: 'directions_car',
    ruta: '/vehiculos',
    roles: ['Administrador', 'Jefe de Flota'],
  },
  {
    etiqueta: 'Documentos',
    icono: 'description',
    ruta: '/documentos',
    roles: ['Administrador', 'Jefe de Flota'],
  },
  {
    etiqueta: 'Planes',
    icono: 'build',
    ruta: '/planes',
    roles: ['Administrador', 'Jefe de Flota'],
  },
  {
    etiqueta: 'Programaciones',
    icono: 'event_note',
    ruta: '/programaciones',
    roles: ['Administrador', 'Jefe de Flota'],
  },
  {
    etiqueta: 'Órdenes',
    icono: 'assignment',
    ruta: '/ordenes',
    roles: ['Administrador', 'Jefe de Flota', 'Mecánico'],
  },
  {
    etiqueta: 'Repuestos',
    icono: 'inventory_2',
    ruta: '/repuestos',
    roles: ['Administrador', 'Jefe de Flota', 'Mecánico'],
  },
  {
    etiqueta: 'Alertas',
    icono: 'notifications',
    ruta: '/alertas',
    roles: ['Administrador', 'Jefe de Flota', 'Mecánico'],
  },
  {
    etiqueta: 'Inicio',
    icono: 'home',
    ruta: '/inicio',
    roles: ['Mecánico', 'Conductor'],
  },
  {
    etiqueta: 'Kilometraje',
    icono: 'speed',
    ruta: '/kilometraje',
    roles: ['Conductor'],
  },
  {
    etiqueta: 'Mis reportes',
    icono: 'report',
    ruta: '/mis-reportes',
    roles: ['Conductor'],
  },
  {
    etiqueta: 'Reportar falla',
    icono: 'report_problem',
    ruta: '/reportar-falla',
    roles: ['Conductor'],
  },
];

@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  templateUrl: './layout.component.html',
  styleUrl: './layout.component.css',
})
export class LayoutComponent {
  private readonly router = inject(Router);
  private readonly auth = inject(AuthService);
  private readonly alertService = inject(AlertService);

  readonly usuario = this.auth.usuario;
  readonly iniciales = this.auth.iniciales;
  readonly pendientes = this.alertService.pendientes;
  readonly titulo = signal('Dashboard');
  readonly sidebarAbierta = signal(false);

  readonly menu = computed(() => {
    const rol = this.auth.rol();
    if (!rol) {
      return [];
    }
    return MENU.filter((item) => item.roles.includes(rol));
  });

  readonly puedeVerAlertas = computed(() =>
    this.auth.hasAnyRole('Administrador', 'Jefe de Flota', 'Mecánico'),
  );

  constructor() {
    this.actualizarTitulo();

    if (this.puedeVerAlertas()) {
      this.alertService.refresh();
    }

    this.router.events
      .pipe(filter((evento): evento is NavigationEnd => evento instanceof NavigationEnd))
      .subscribe(() => {
        this.actualizarTitulo();
        this.sidebarAbierta.set(false);

        if (this.puedeVerAlertas()) {
          this.alertService.refresh();
        }
      });
  }

  cerrarSesion(): void {
    this.auth.logout();
  }

  alternarSidebar(): void {
    this.sidebarAbierta.update((abierta) => !abierta);
  }

  cerrarSidebar(): void {
    this.sidebarAbierta.set(false);
  }

  private actualizarTitulo(): void {
    let ruta = this.router.routerState.snapshot.root;
    let titulo = 'Dashboard';
    while (ruta) {
      const dataTitulo = ruta.data['title'];
      if (typeof dataTitulo === 'string') {
        titulo = dataTitulo;
      }
      if (!ruta.firstChild) {
        break;
      }
      ruta = ruta.firstChild;
    }
    this.titulo.set(titulo);
  }
}
