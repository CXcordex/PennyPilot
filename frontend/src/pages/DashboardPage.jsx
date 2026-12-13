import { useCallback, useEffect, useState } from 'react';
import { RefreshCw } from 'lucide-react';
import toast from 'react-hot-toast';
import SummaryCards from '../components/dashboard/SummaryCards';
import RecentTransactionsCard from '../components/dashboard/RecentTransactionsCard';
import {
  CategoryBreakdownChart,
  FinanceDonutChart,
  MonthlyComparisonBarChart,
  TrendLineChart,
} from '../components/charts/FinancialCharts';
import ReportActions from '../components/common/ReportActions';
import { SkeletonCard } from '../components/common/EmptyState';
import { dashboardApi } from '../services/endpoints';
import { useAuth } from '../hooks/useAuth';
import { extractErrorMessage } from '../utils/formatters';

export default function DashboardPage() {
  const { user } = useAuth();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const summary = await dashboardApi.getSummary();
      setData(summary);
    } catch (err) {
      const msg = extractErrorMessage(err, 'Failed to load dashboard summary.');
      setError(msg);
      toast.error(msg);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  if (loading) {
    return (
      <div className="space-y-6">
        <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
          <SkeletonCard rows={2} />
          <SkeletonCard rows={2} />
          <SkeletonCard rows={2} />
        </div>
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <SkeletonCard rows={6} />
          <SkeletonCard rows={6} />
        </div>
      </div>
    );
  }

  if (error && !data) {
    return (
      <div className="rounded-2xl border border-rose-200 bg-rose-50 p-6 text-center">
        <p className="text-sm font-medium text-rose-700">{error}</p>
        <button
          type="button"
          onClick={loadDashboard}
          className="mt-4 inline-flex items-center gap-2 rounded-xl bg-rose-600 px-4 py-2 text-sm font-semibold text-white hover:bg-rose-700"
        >
          <RefreshCw className="h-4 w-4" />
          Retry
        </button>
      </div>
    );
  }

  const displayName = data?.user?.fullName || user?.fullName || 'there';

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Welcome back, {displayName}
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Here is your live financial overview across income, expenses, and categories.
          </p>
        </div>
        <ReportActions reportType="combined" />
      </div>

      <SummaryCards
        totalBalance={data?.totalBalance}
        totalIncome={data?.totalIncome}
        totalExpense={data?.totalExpense}
      />

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
          <h2 className="mb-3 text-base font-semibold text-slate-900">Financial Overview</h2>
          <FinanceDonutChart
            totalIncome={data?.totalIncome}
            totalExpense={data?.totalExpense}
            totalBalance={data?.totalBalance}
          />
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
          <h2 className="mb-3 text-base font-semibold text-slate-900">
            Monthly Income vs Expenses
          </h2>
          <MonthlyComparisonBarChart data={data?.monthlyOverview || []} />
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
          <h2 className="mb-3 text-base font-semibold text-slate-900">
            Income Trend (Last 30 Days)
          </h2>
          <TrendLineChart
            data={data?.incomeTrend || []}
            dataKey="income"
            label="Income"
            color="#059669"
          />
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
          <h2 className="mb-3 text-base font-semibold text-slate-900">
            Expense Trend (Last 30 Days)
          </h2>
          <TrendLineChart
            data={data?.expenseTrend || []}
            dataKey="expense"
            label="Expenses"
            color="#e11d48"
          />
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
          <h2 className="mb-3 text-base font-semibold text-slate-900">
            Category-wise Expenditure
          </h2>
          <CategoryBreakdownChart
            items={data?.expenseByCategory || []}
            emptyMessage="Record expenses to see category distribution."
          />
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
          <h2 className="mb-3 text-base font-semibold text-slate-900">Category-wise Income</h2>
          <CategoryBreakdownChart
            items={data?.incomeByCategory || []}
            emptyMessage="Record income entries to see category distribution."
          />
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <RecentTransactionsCard
          title="Recent Transactions"
          items={data?.recentTransactions || []}
          viewAllPath="/transactions"
        />
        <RecentTransactionsCard
          title="Recent Income"
          items={data?.recentIncomes || []}
          viewAllPath="/income"
          emptyText="No income records yet."
        />
        <RecentTransactionsCard
          title="Recent Expenses"
          items={data?.recentExpenses || []}
          viewAllPath="/expenses"
          emptyText="No expense records yet."
        />
      </div>
    </div>
  );
}
