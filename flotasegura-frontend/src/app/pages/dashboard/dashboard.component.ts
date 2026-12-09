import {
  Component,
  ElementRef,
  OnDestroy,
  OnInit,
  AfterViewInit,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { catchError, forkJoin, of } from 'rxjs';
import Chart from 'chart.js/auto';
import { ApiService } from '../../core/api.service';
import { currency } from '../../core/format';
import { Dashboard, OrdenTrabajo } from '../../core/models';

interface Kpi {
  etiqueta: string;
  valor: number | string;
  icono: string;
  clase: string;
  /** HU16: aclara los indicadores que no dependen del periodo. */
  nota?: string;
}

function porcentaje(valor: number | null | undefined): string {
  return valor === null || valor === undefined ? 'Sin datos' : `${valor} %`;
}

const ESTADOS_BASE = ['ABIERTA', 'EN_PROCESO', 'CERRADA'];
const ETIQUETAS_ESTADO: Record<string, string> = {
  ABIERTA: 'Abierta',
  EN_PROCESO: 'En proceso',
  CERRADA: 'Cerrada',
  CANCELADA: 'Cancelada',
};
const COLORES = ['#2e75b6', '#f5a623', '#16a34a', '#64748b', '#b91c1c'];

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css',
})
export class DashboardComponent implements OnInit, OnDestroy, AfterViewInit {
  private readonly api = inject(ApiService);
  private readonly chartCanvas = viewChild<ElementRef<HTMLCanvasElement>>('chart');
  private readonly chartTipoCanvas = viewChild<ElementRef<HTMLCanvasElement>>('chartTipo');

  /** HU16: periodo de análisis (vacío = mes en curso, lo decide el backend). */
  readonly desde = signal('');
  readonly hasta = signal('');
  readonly currency = currency;

  readonly dashboard = signal<Dashboard | null>(null);
  readonly ordenes = signal<OrdenTrabajo[]>([]);
  readonly cargando = signal(true);
  readonly error = signal<string | null>(null);

  readonly kpis = computed<Kpi[]>(() => {
    const datos = this.dashboard();
    return [
      {
        etiqueta: 'Vehículos registrados',
        valor: datos?.totalVehiculos ?? 0,
        icono: 'directions_car',
        clase: 'azul',
        nota: 'Estado actual',
      },
      {
        etiqueta: 'Órdenes pendientes',
        valor: datos?.ordenesAbiertas ?? 0,
        icono: 'assignment',
        clase: 'ambar',
      },
      {
        etiqueta: 'Alertas sin atender',
        valor: datos?.alertasPendientes ?? 0,
        icono: 'notifications_active',
        clase: 'rojo',
      },
      {
        etiqueta: 'Fallas abiertas',
        valor: datos?.fallasAbiertas ?? 0,
        icono: 'report_problem',
        clase: 'rojo',
      },
      {
        etiqueta: 'Repuestos bajo stock',
        valor: datos?.repuestosBajoStock ?? 0,
        icono: 'inventory_2',
        clase: 'gris',
        nota: 'Estado actual',
      },
    ];
  });

  /** HU16: indicadores de gestión del periodo. */
  readonly indicadores = computed<Kpi[]>(() => {
    const datos = this.dashboard();
    return [
      {
        etiqueta: 'Disponibilidad de la flota',
        valor: porcentaje(datos?.disponibilidadFlota),
        icono: 'local_shipping',
        clase: 'azul',
      },
      {
        etiqueta: 'Cumplimiento del preventivo',
        valor: porcentaje(datos?.cumplimientoPreventivo),
        icono: 'event_available',
        clase: 'azul',
      },
      {
        etiqueta: 'Costo de mantenimiento',
        valor: currency(datos?.costoMantenimiento ?? 0),
        icono: 'payments',
        clase: 'ambar',
      },
      {
        etiqueta: 'Tiempo promedio en taller',
        valor: `${datos?.tiempoPromedioTallerDias ?? 0} días`,
        icono: 'build',
        clase: 'gris',
      },
    ];
  });

  readonly topCosto = computed(() => this.dashboard()?.topCostoPorKm ?? []);

  /** HU16: el gráfico por estado solo cuenta las órdenes abiertas dentro del periodo. */
  readonly ordenesPeriodo = computed(() => {
    const datos = this.dashboard();
    if (!datos) {
      return [];
    }
    return this.ordenes().filter((orden) => {
      const dia = orden.fechaApertura?.slice(0, 10);
      return !!dia && dia >= datos.desde && dia <= datos.hasta;
    });
  });

  private chart: Chart | null = null;
  private chartTipo: Chart | null = null;
  private vistaLista = false;

  ngOnInit(): void {
    this.cargar();
  }

  ngAfterViewInit(): void {
    this.vistaLista = true;
    this.renderizarGrafico();
  }

  ngOnDestroy(): void {
    this.chart?.destroy();
    this.chart = null;
    this.chartTipo?.destroy();
    this.chartTipo = null;
  }

  cambiarDesde(evento: Event): void {
    this.desde.set((evento.target as HTMLInputElement).value);
  }

  cambiarHasta(evento: Event): void {
    this.hasta.set((evento.target as HTMLInputElement).value);
  }

  aplicarFiltro(): void {
    if (this.desde() && this.hasta() && this.desde() > this.hasta()) {
      this.error.set('La fecha inicial no puede ser posterior a la fecha final.');
      return;
    }
    this.cargar();
  }

  limpiarFiltro(): void {
    this.desde.set('');
    this.hasta.set('');
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);

    forkJoin({
      dashboard: this.api.dashboard(this.desde() || undefined, this.hasta() || undefined),
      ordenes: this.api.ordenes().pipe(catchError(() => of([] as OrdenTrabajo[]))),
    }).subscribe({
      next: ({ dashboard, ordenes }) => {
        this.dashboard.set(dashboard);
        this.ordenes.set(ordenes);
        this.cargando.set(false);
        this.renderizarGrafico();
      },
      error: (error: unknown) => {
        this.cargando.set(false);
        if (error instanceof HttpErrorResponse && error.status === 422 && error.error?.mensaje) {
          this.error.set(error.error.mensaje);
        } else if (error instanceof HttpErrorResponse && error.status === 0) {
          this.error.set('No se pudo conectar con el servidor. Inténtalo más tarde.');
        } else {
          this.error.set('No se pudieron cargar los indicadores del dashboard.');
        }
      },
    });
  }

  private renderizarGrafico(): void {
    if (!this.vistaLista) {
      return;
    }
    this.renderizarGraficoTipo();
    const canvas = this.chartCanvas()?.nativeElement;
    if (!canvas) {
      return;
    }

    const ordenes = this.ordenesPeriodo();
    const estados = [...ESTADOS_BASE];
    for (const orden of ordenes) {
      if (!estados.includes(orden.estado)) {
        estados.push(orden.estado);
      }
    }
    const conteo = new Map<string, number>();
    for (const estado of estados) {
      conteo.set(estado, 0);
    }
    for (const orden of ordenes) {
      conteo.set(orden.estado, (conteo.get(orden.estado) ?? 0) + 1);
    }

    this.chart?.destroy();
    this.chart = new Chart(canvas, {
      type: 'bar',
      data: {
        labels: estados.map((estado) => ETIQUETAS_ESTADO[estado] ?? estado),
        datasets: [
          {
            label: 'Órdenes',
            data: estados.map((estado) => conteo.get(estado) ?? 0),
            backgroundColor: estados.map(
              (_estado, indice) => COLORES[indice % COLORES.length],
            ),
            borderRadius: 6,
            maxBarThickness: 56,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { display: false },
        },
        scales: {
          y: {
            beginAtZero: true,
            ticks: { precision: 0, stepSize: 1, color: '#64748b' },
            grid: { color: '#e2e8f0' },
          },
          x: {
            ticks: { color: '#64748b' },
            grid: { display: false },
          },
        },
      },
    });
  }

  /** HU16: órdenes preventivas contra correctivas abiertas en el periodo. */
  private renderizarGraficoTipo(): void {
    const canvas = this.chartTipoCanvas()?.nativeElement;
    if (!canvas) {
      return;
    }
    const datos = this.dashboard();
    this.chartTipo?.destroy();
    this.chartTipo = new Chart(canvas, {
      type: 'doughnut',
      data: {
        labels: ['Preventivas', 'Correctivas'],
        datasets: [
          {
            data: [datos?.ordenesPreventivas ?? 0, datos?.ordenesCorrectivas ?? 0],
            backgroundColor: ['#2e75b6', '#f5a623'],
            borderWidth: 0,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { position: 'bottom' } },
      },
    });
  }
}
