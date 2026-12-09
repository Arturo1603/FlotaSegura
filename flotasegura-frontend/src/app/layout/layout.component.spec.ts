import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { vi } from 'vitest';
import { AuthService } from '../core/auth.service';
import { AlertService } from '../core/alert.service';
import { LayoutComponent } from './layout.component';

describe('LayoutComponent', () => {
  const rol = signal('Jefe de Flota');

  const alertasMock = {
    pendientes: signal(2),
    refresh: vi.fn(),
  };

  beforeEach(async () => {
    rol.set('Jefe de Flota');
    alertasMock.refresh.mockClear();

    await TestBed.configureTestingModule({
      imports: [LayoutComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: {
            usuario: signal(null),
            iniciales: signal('MQ'),
            rol,
            hasAnyRole: (...roles: string[]) => roles.includes(rol()),
            logout: vi.fn(),
          },
        },
        {
          provide: AlertService,
          useValue: alertasMock,
        },
      ],
    }).compileComponents();
  });

  it('muestra la campana y el contador al jefe de flota', () => {
    const fixture = TestBed.createComponent(LayoutComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.campana')).toBeTruthy();

    expect(fixture.nativeElement.querySelector('.contador').textContent).toContain('2');

    expect(alertasMock.refresh).toHaveBeenCalled();
  });

  it('oculta la campana al conductor', () => {
    rol.set('Conductor');

    const fixture = TestBed.createComponent(LayoutComponent);
    fixture.detectChanges();

    expect(fixture.nativeElement.querySelector('.campana')).toBeNull();

    expect(alertasMock.refresh).not.toHaveBeenCalled();
  });
});
