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
import { Dashboard, OrdenTrabajo } from '../../core/models';

interface Kpi {
  etiqueta: string;
  valor: number;
  icono: string;
  clase: string;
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
      },
      {
        etiqueta: 'Órdenes abiertas',
        valor: datos?.ordenesAbiertas ?? 0,
        icono: 'assignment',
        clase: 'ambar',
      },
      {
        etiqueta: 'Alertas pendientes',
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
      },
    ];
  });

  private chart: Chart | null = null;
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
  }

  cargar(): void {
    this.cargando.set(true);
    this.error.set(null);

    forkJoin({
      dashboard: this.api.dashboard(),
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
        if (error instanceof HttpErrorResponse && error.status === 0) {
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
    const canvas = this.chartCanvas()?.nativeElement;
    if (!canvas) {
      return;
    }

    const ordenes = this.ordenes();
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
}
