import { currency, date, dateTime, km } from './format';

describe('Format', () => {
  it('formatea montos monetarios', () => {
    expect(currency(1500.5)).toBe('S/ 1 500.50');
    expect(currency(null)).toBe('S/ 0.00');
    expect(currency(undefined)).toBe('S/ 0.00');
    expect(currency(NaN)).toBe('S/ 0.00');
  });

  it('formatea fechas', () => {
    expect(date('2026-12-09')).toBe('09/12/2026');
    expect(date(null)).toBe('—');
    expect(date(undefined)).toBe('—');
    expect(date('invalido')).toBe('—');
  });

  it('formatea fechas con hora', () => {
    expect(dateTime('2026-12-09T10:30:00')).toBe('09/12/2026 10:30');
    expect(dateTime('2026-12-09')).toBe('09/12/2026');
    expect(dateTime(null)).toBe('—');
    expect(dateTime(undefined)).toBe('—');
  });

  it('formatea el kilometraje', () => {
    expect(km(85000)).toBe('85 000 km');
    expect(km(null)).toBe('0 km');
    expect(km(undefined)).toBe('0 km');
    expect(km(NaN)).toBe('0 km');
  });
});
