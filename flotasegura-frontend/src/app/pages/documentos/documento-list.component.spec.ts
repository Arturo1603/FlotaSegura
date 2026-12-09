import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { ActivatedRoute, convertToParamMap } from '@angular/router';
import { vi } from 'vitest';
import { DocumentoVehicular, Vehiculo } from '../../core/models';
import { DocumentoListComponent } from './documento-list.component';

describe('DocumentoListComponent', () => {
  let fixture: ComponentFixture<DocumentoListComponent>;
  let component: DocumentoListComponent;
  let httpMock: HttpTestingController;

  const rutaMock = {
    snapshot: {
      queryParamMap: convertToParamMap({}),
    },
  };

  const vehiculoMock: Vehiculo = {
    id: 1,
    placa: 'ABC-123',
    marca: 'Toyota',
    modelo: 'Hilux',
    anio: 2020,
    tipo: 'CAMIONETA',
    kmActual: 15000,
    estado: 'ACTIVO',
    conductorId: null,
    conductorNombre: null,
  };

  const documentoMock: DocumentoVehicular = {
    id: 7,
    vehiculoId: 1,
    tipo: 'SOAT',
    numero: '123',
    fechaEmision: '2026-01-15',
    fechaVencimiento: '2027-01-15',
    archivoUrl: '/api/v1/vehiculos/1/documentos/7/archivo',
  };

  const rutaDocumentos = '/api/v1/vehiculos/1/documentos';

  const pdf = new File(['%PDF-1.7'], 'soat.pdf', { type: 'application/pdf' });

  beforeEach(async () => {
    rutaMock.snapshot.queryParamMap = convertToParamMap({});

    await TestBed.configureTestingModule({
      imports: [DocumentoListComponent],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: ActivatedRoute,
          useValue: rutaMock,
        },
      ],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
    vi.restoreAllMocks();
    vi.unstubAllGlobals();
    vi.useRealTimers();
  });

  function crearComponente(): void {
    fixture = TestBed.createComponent(DocumentoListComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  }

  function cargarDatos(documentos: DocumentoVehicular[] = []): void {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos').flush([vehiculoMock]);

    fixture.detectChanges();

    const selector = fixture.nativeElement.querySelector('#vehiculoId') as HTMLSelectElement;

    selector.value = '1';
    selector.dispatchEvent(new Event('change'));

    httpMock.expectOne(rutaDocumentos).flush(documentos);

    fixture.detectChanges();
  }

  function completarFormulario(): void {
    component.formulario.patchValue({
      tipo: 'SOAT',
      numero: '123',
      fechaEmision: '2026-01-15',
      fechaVencimiento: '2027-01-15',
    });

    component.seleccionarArchivo({
      target: { files: [pdf] },
    } as unknown as Event);
  }

  it('muestra el estado de carga inicial', () => {
    crearComponente();

    expect(fixture.nativeElement.textContent).toContain('Cargando vehículos…');

    httpMock.expectOne('/api/v1/vehiculos').flush([]);
  });

  it('muestra los documentos del vehículo seleccionado', () => {
    cargarDatos([documentoMock]);

    expect(component.documentos()).toEqual([documentoMock]);

    expect(fixture.nativeElement.textContent).toContain('SOAT');

    expect(fixture.nativeElement.textContent).toContain('Descargar');
  });

  it('muestra el estado vacío cuando no hay documentos', () => {
    cargarDatos();

    expect(fixture.nativeElement.textContent).toContain(
      'Este vehículo no tiene documentos registrados.',
    );
  });

  it('selecciona automáticamente el vehículo recibido en la ruta', () => {
    rutaMock.snapshot.queryParamMap = convertToParamMap({
      vehiculoId: '1',
    });

    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos').flush([vehiculoMock]);

    httpMock.expectOne(rutaDocumentos).flush([documentoMock]);

    expect(component.vehiculoId()).toBe(1);
    expect(component.documentos().length).toBe(1);
  });

  it('muestra un error si no puede cargar los vehículos', () => {
    crearComponente();

    httpMock.expectOne('/api/v1/vehiculos').flush({}, { status: 500, statusText: 'Server Error' });

    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('No se pudieron cargar los vehículos.');
  });

  it('muestra un error si no puede cargar los documentos', () => {
    cargarDatos();

    component.cargarDocumentos(1);

    httpMock.expectOne(rutaDocumentos).flush({}, { status: 500, statusText: 'Server Error' });

    expect(component.error()).toBe('No se pudieron cargar los documentos.');
  });

  it('no registra un formulario inválido', () => {
    cargarDatos();

    component.crear();

    fixture.detectChanges();

    expect(component.formulario.invalid).toBe(true);

    expect(fixture.nativeElement.querySelector('.field-error')).toBeTruthy();

    httpMock.expectNone(rutaDocumentos);
  });

  it('rechaza una fecha de vencimiento anterior a la emisión', () => {
    cargarDatos();
    completarFormulario();

    component.formulario.controls.fechaVencimiento.setValue('2026-01-14');

    component.crear();

    expect(component.error()).toContain('La fecha de vencimiento debe ser posterior');

    httpMock.expectNone(rutaDocumentos);
  });

  it('rechaza un documento sin archivo', () => {
    cargarDatos();
    completarFormulario();

    component.archivo.set(null);
    component.crear();

    expect(component.error()).toBe('Debes adjuntar un archivo.');

    httpMock.expectNone(rutaDocumentos);
  });

  it('rechaza un archivo mayor a 5 MB', () => {
    cargarDatos();
    completarFormulario();

    component.archivo.set(new File([new Uint8Array(5 * 1024 * 1024 + 1)], 'grande.pdf'));

    component.crear();

    expect(component.error()).toBe('El archivo no puede superar los 5 MB.');

    httpMock.expectNone(rutaDocumentos);
  });

  it('rechaza una extensión no permitida', () => {
    cargarDatos();
    completarFormulario();

    component.archivo.set(new File(['contenido'], 'archivo.txt'));

    component.crear();

    expect(component.error()).toBe('Solo se permiten archivos PDF, JPG o PNG.');

    httpMock.expectNone(rutaDocumentos);
  });

  it('registra el documento utilizando multipart y actualiza el listado', () => {
    cargarDatos();
    completarFormulario();

    component.crear();

    const peticion = httpMock.expectOne(rutaDocumentos);

    expect(peticion.request.method).toBe('POST');

    const datos = peticion.request.body as FormData;

    expect(datos.get('tipo')).toBe('SOAT');
    expect(datos.get('numero')).toBe('123');
    expect(datos.get('fechaEmision')).toBe('2026-01-15');
    expect(datos.get('fechaVencimiento')).toBe('2027-01-15');
    expect((datos.get('archivo') as File).name).toBe('soat.pdf');

    peticion.flush(documentoMock);

    httpMock.expectOne(rutaDocumentos).flush([documentoMock]);

    fixture.detectChanges();

    expect(component.exito()).toBe('Documento agregado correctamente.');

    expect(component.documentos().length).toBe(1);
    expect(component.archivo()).toBeNull();
    expect(component.guardando()).toBe(false);
  });

  it('permite registrar documentos sin fecha de vencimiento', () => {
    cargarDatos();
    completarFormulario();

    component.formulario.controls.fechaVencimiento.setValue('');

    component.crear();

    const peticion = httpMock.expectOne(rutaDocumentos);
    const datos = peticion.request.body as FormData;

    expect(datos.has('fechaVencimiento')).toBe(false);

    peticion.flush(documentoMock);

    httpMock.expectOne(rutaDocumentos).flush([documentoMock]);
  });

  it('muestra el mensaje de error devuelto por el backend', () => {
    cargarDatos();
    completarFormulario();

    component.crear();

    httpMock.expectOne(rutaDocumentos).flush(
      {
        mensaje: 'El archivo no puede superar los 5 MB.',
      },
      {
        status: 413,
        statusText: 'Content Too Large',
      },
    );

    expect(component.guardando()).toBe(false);

    expect(component.error()).toBe('El archivo no puede superar los 5 MB.');
  });

  it('descarga el archivo del documento', () => {
    cargarDatos([documentoMock]);

    const crearUrl = vi.fn(() => 'blob:documento');
    const revocarUrl = vi.fn();

    vi.stubGlobal(
      'URL',
      class extends URL {
        static override createObjectURL = crearUrl;
        static override revokeObjectURL = revocarUrl;
      },
    );

    const click = vi
      .spyOn(HTMLAnchorElement.prototype, 'click')
      .mockImplementation(() => undefined);

    vi.useFakeTimers();

    component.descargar(documentoMock);

    const peticion = httpMock.expectOne('/api/v1/vehiculos/1/documentos/7/archivo');

    expect(peticion.request.method).toBe('GET');
    expect(peticion.request.responseType).toBe('blob');

    peticion.flush(new Blob(['%PDF-1.7'], { type: 'application/pdf' }), {
      headers: {
        'Content-Disposition': 'attachment; filename="documento-7.pdf"',
      },
    });

    expect(crearUrl).toHaveBeenCalled();
    expect(click).toHaveBeenCalled();

    vi.advanceTimersByTime(1000);

    expect(revocarUrl).toHaveBeenCalledWith('blob:documento');
  });

  it('muestra un error si no puede descargar el archivo', () => {
    cargarDatos([documentoMock]);

    component.descargar(documentoMock);

    httpMock.expectOne('/api/v1/vehiculos/1/documentos/7/archivo').flush(new Blob(), {
      status: 404,
      statusText: 'Not Found',
    });

    expect(component.error()).toBe('No se pudo descargar el documento.');
  });
});
