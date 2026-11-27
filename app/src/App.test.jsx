import { render, screen } from '@testing-library/react';
import { vi } from 'vitest';
import App from './App';

vi.mock('./services/EmployeeService', () => ({
  default: {
    getTotal: vi.fn(() => Promise.resolve({ data: { total: 1 } })),
    getEmployeePage: vi.fn(() => Promise.resolve({
      data: {
        result: [{
          id: '1', firstName: 'John', lastName: 'Doe', fullName: 'John Doe (1)',
          position: 'Manager', supervisor: '', supervisorFullName: '', created: '2026-01-01 00:00:00',
        }],
      },
    })),
    getPossibleSupervisors: vi.fn(() => Promise.resolve({ data: { result: [] } })),
  },
}));

test('renders employees from the backend', async () => {
  render(<App />);
  expect(await screen.findByText('John Doe (1)')).toBeInTheDocument();
  expect(screen.getByRole('button', { name: 'Add' })).toBeInTheDocument();
});
