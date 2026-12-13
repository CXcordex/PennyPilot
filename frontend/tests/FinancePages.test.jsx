import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router-dom';
import { describe, expect, it, vi } from 'vitest';
import DashboardPage from '../src/pages/DashboardPage';
import TransactionModalForm from '../src/components/income/TransactionModalForm';
import TransactionsPage from '../src/pages/TransactionsPage';
import { AuthContext } from '../src/context/authContextValue';
import * as endpoints from '../src/services/endpoints';

vi.mock('../src/services/endpoints', () => ({
  dashboardApi: { getSummary: vi.fn() },
  categoryApi: { list: vi.fn() },
  transactionApi: { filter: vi.fn() },
  reportApi: { download: vi.fn(), email: vi.fn() },
  incomeApi: { list: vi.fn(), create: vi.fn(), update: vi.fn(), remove: vi.fn() },
  expenseApi: { list: vi.fn(), create: vi.fn(), update: vi.fn(), remove: vi.fn() },
  profileApi: { get: vi.fn() },
  authApi: { login: vi.fn(), signup: vi.fn() },
}));

function wrap(ui) {
  return render(
    <AuthContext.Provider
      value={{
        user: { id: 1, fullName: 'Aarav Mehta', email: 'aarav@example.com' },
        token: 'jwt',
        isAuthenticated: true,
        loading: false,
      }}
    >
      <MemoryRouter>{ui}</MemoryRouter>
    </AuthContext.Provider>
  );
}

describe('Dashboard, Forms, and Transaction Filtering', () => {
  it('renders loading skeleton then real dashboard metrics', async () => {
    endpoints.dashboardApi.getSummary.mockResolvedValue({
      user: { fullName: 'Aarav Mehta' },
      totalBalance: 45000,
      totalIncome: 65000,
      totalExpense: 20000,
      recentTransactions: [
        {
          id: 1,
          type: 'INCOME',
          name: 'Salary',
          amount: 65000,
          date: '2026-12-01',
          categoryName: 'Salary',
          categoryIcon: '💼',
        },
      ],
      recentIncomes: [],
      recentExpenses: [],
      incomeTrend: [],
      expenseTrend: [],
      monthlyOverview: [],
      expenseByCategory: [],
      incomeByCategory: [],
    });

    wrap(<DashboardPage />);

    await waitFor(() => {
      expect(screen.getByText(/Welcome back, Aarav Mehta/i)).toBeInTheDocument();
    });
    expect(screen.getByText('₹45,000.00')).toBeInTheDocument();
    expect(screen.getByText('₹65,000.00')).toBeInTheDocument();
    expect(screen.getByText('₹20,000.00')).toBeInTheDocument();
  });

  it('submits valid income/expense form with selected category', async () => {
    const user = userEvent.setup();
    const onSubmit = vi.fn().mockResolvedValue();

    render(
      <TransactionModalForm
        isOpen
        onClose={vi.fn()}
        onSubmit={onSubmit}
        typeLabel="Expense"
        categories={[
          { id: 10, name: 'Food', icon: '🍽️' },
          { id: 11, name: 'Rent', icon: '🏠' },
        ]}
      />
    );

    await user.type(screen.getByLabelText(/expense title/i), 'Team Lunch');
    await user.selectOptions(screen.getByLabelText(/category/i), '10');
    await user.type(screen.getByLabelText(/amount/i), '850');
    await user.click(screen.getByRole('button', { name: /add expense/i }));

    await waitFor(() => {
      expect(onSubmit).toHaveBeenCalledWith(
        expect.objectContaining({
          name: 'Team Lunch',
          categoryId: 10,
          amount: 850,
        })
      );
    });
  });

  it('renders empty state and applies transaction filters', async () => {
    const user = userEvent.setup();
    endpoints.categoryApi.list.mockResolvedValue([
      { id: 1, name: 'Salary', type: 'INCOME', icon: '💼' },
    ]);
    endpoints.transactionApi.filter.mockResolvedValue({
      items: [],
      page: 0,
      size: 10,
      totalElements: 0,
      totalPages: 0,
      totalIncome: 0,
      totalExpense: 0,
      netTotal: 0,
    });

    wrap(<TransactionsPage />);

    await waitFor(() => {
      expect(screen.getByText(/No matching transactions/i)).toBeInTheDocument();
    });

    await user.selectOptions(screen.getByLabelText(/transaction type/i), 'INCOME');

    await waitFor(() => {
      expect(endpoints.transactionApi.filter).toHaveBeenCalledWith(
        expect.objectContaining({ type: 'INCOME' })
      );
    });
  });
});
