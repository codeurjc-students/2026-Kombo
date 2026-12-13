import { fireEvent, screen, within } from '@testing-library/react';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { getExtras, getIngredients, replaceExtras } from '../services/productService';
import { getSettings, updateSettings } from '../services/settingsService';
import { ADMIN, CUSTOMER, chooseOption, renderApp } from '../test-utils';

vi.mock('../services/settingsService', () => ({ getSettings: vi.fn(), updateSettings: vi.fn() }));
vi.mock('../services/productService', async (importOriginal) => ({
  ...(await importOriginal()),
  getExtras: vi.fn(),
  getIngredients: vi.fn(),
  replaceExtras: vi.fn(),
}));

const BACON = { ingredientId: 1, name: 'Bacon', unit: 'lonchas', quantity: 1, price: 1, maxUnits: 2 };

describe('AdminSettingsPage', () => {
  beforeEach(() => {
    getSettings
      .mockReset()
      .mockResolvedValue({
        deliveryCost: 2.5,
        freeDeliveryThreshold: 25,
        cancellationFeePercent: 80,
        mediumSupplement: 0.5,
        largeSupplement: 1,
      });
    updateSettings.mockReset().mockResolvedValue({
      deliveryCost: 3.2,
      freeDeliveryThreshold: 25,
      cancellationFeePercent: 60,
      mediumSupplement: 0.6,
      largeSupplement: 1.2,
    });
    getIngredients.mockReset().mockResolvedValue([
      { id: 1, name: 'Bacon', unit: 'lonchas' },
      { id: 2, name: 'Queso cheddar', unit: 'lonchas' },
    ]);
    getExtras.mockReset().mockImplementation((category) => Promise.resolve(category === 'Burgers' ? [BACON] : []));
    replaceExtras.mockReset();
  });

  it('lets the administrator change the extras of the burgers', async () => {
    replaceExtras.mockImplementation((category, extras) =>
      Promise.resolve(extras.map((extra) => ({ ...extra, name: extra.ingredientId === 1 ? 'Bacon' : 'Queso' }))),
    );
    renderApp('/admin/settings', { user: ADMIN });

    const burgers = within(await screen.findByRole('form', { name: 'Extras de hamburguesas' }));
    // The desserts are customized with their groups of ingredients, not with extras
    expect(screen.queryByRole('form', { name: 'Extras de postres' })).not.toBeInTheDocument();
    expect(burgers.getByLabelText('Precio del extra 1')).toHaveValue('1,00');
    fireEvent.change(burgers.getByLabelText('Precio del extra 1'), { target: { value: '1,20' } });
    fireEvent.click(burgers.getByRole('button', { name: 'Añadir extra' }));
    chooseOption('Extra 2 de hamburguesas', 'Queso cheddar');
    fireEvent.change(burgers.getByLabelText('Precio del extra 2'), { target: { value: '0,80' } });
    fireEvent.change(burgers.getByLabelText('Máximo de unidades del extra 2'), { target: { value: '3' } });
    fireEvent.click(burgers.getByRole('button', { name: 'Guardar extras de hamburguesas' }));

    expect(await burgers.findByText('Extras de hamburguesas guardados.')).toBeInTheDocument();
    expect(replaceExtras).toHaveBeenCalledWith('Burgers', [
      { ingredientId: 1, quantity: 1, price: 1.2, maxUnits: 2 },
      { ingredientId: 2, quantity: 1, price: 0.8, maxUnits: 3 },
    ]);
  });

  it('does not save an extra repeated or without ingredient', async () => {
    renderApp('/admin/settings', { user: ADMIN });

    const burgers = within(await screen.findByRole('form', { name: 'Extras de hamburguesas' }));
    fireEvent.click(burgers.getByRole('button', { name: 'Añadir extra' }));
    fireEvent.click(burgers.getByRole('button', { name: 'Guardar extras de hamburguesas' }));
    expect(burgers.getByText('Elige el ingrediente de cada extra o quita la línea.')).toBeInTheDocument();
    chooseOption('Extra 2 de hamburguesas', 'Bacon');
    fireEvent.click(burgers.getByRole('button', { name: 'Guardar extras de hamburguesas' }));
    expect(burgers.getByText('Cada ingrediente aparece una sola vez.')).toBeInTheDocument();
    expect(replaceExtras).not.toHaveBeenCalled();
  });

  it('lets the administrator change the delivery cost, the cancellation fee and the size supplements', async () => {
    renderApp('/admin/settings', { user: ADMIN });
    const input = await screen.findByLabelText('Gastos de envío a domicilio');
    const fee = screen.getByLabelText('Gasto de cancelación de un pedido listo');
    const medium = screen.getByLabelText('Suplemento mediano');
    const large = screen.getByLabelText('Suplemento grande');
    expect(input).toHaveValue(2.5);
    expect(fee).toHaveValue(80);
    expect(medium).toHaveValue(0.5);
    expect(large).toHaveValue(1);

    fireEvent.change(input, { target: { value: '3.20' } });
    fireEvent.change(fee, { target: { value: '60' } });
    fireEvent.change(medium, { target: { value: '0.60' } });
    fireEvent.change(large, { target: { value: '1.20' } });
    fireEvent.click(screen.getByRole('button', { name: 'Guardar' }));

    expect(
      await screen.findByText(/Ajustes guardados: envío de 3,20.€ y gasto de cancelación del 60 %/),
    ).toBeInTheDocument();
    expect(screen.getByText(/suplementos de 0,60.€ \(mediano\) y 1,20.€ \(grande\)/)).toBeInTheDocument();
    expect(updateSettings).toHaveBeenCalledWith({
      deliveryCost: 3.2,
      cancellationFeePercent: 60,
      mediumSupplement: 0.6,
      largeSupplement: 1.2,
    });
  });

  it('shows an error when the cost cannot be saved or loaded', async () => {
    updateSettings.mockRejectedValue(new Error('offline'));
    const { router } = renderApp('/admin/settings', { user: ADMIN });
    fireEvent.click(await screen.findByRole('button', { name: 'Guardar' }));
    expect(await screen.findByText('No hemos podido guardar los ajustes.')).toBeInTheDocument();
    router.dispose();
  });

  it('shows an error when the settings cannot be loaded', async () => {
    getSettings.mockRejectedValue(new Error('offline'));
    renderApp('/admin/settings', { user: ADMIN });

    expect(await screen.findByText('No hemos podido cargar los ajustes.')).toBeInTheDocument();
  });

  it('is only for the administrator', () => {
    renderApp('/admin/settings', { user: CUSTOMER });

    expect(screen.queryByLabelText('Gastos de envío a domicilio')).not.toBeInTheDocument();
  });
});
