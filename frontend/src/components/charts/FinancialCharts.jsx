import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  Legend,
  Line,
  LineChart,
  Pie,
  PieChart,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import { CHART_COLORS } from '../../constants/navigation';
import { formatCurrency } from '../../utils/formatters';

function NoChartData({ message = 'No financial data yet for this chart.' }) {
  return (
    <div className="flex h-64 items-center justify-center rounded-xl border border-dashed border-slate-200 bg-slate-50/70 px-4 text-center text-sm text-slate-500">
      {message}
    </div>
  );
}

export function FinanceDonutChart({ totalIncome, totalExpense, totalBalance }) {
  const income = Number(totalIncome ?? 0);
  const expense = Number(totalExpense ?? 0);

  if (income === 0 && expense === 0) {
    return <NoChartData message="Add income or expense records to view your financial overview." />;
  }

  const data = [
    { name: 'Total Income', value: income, color: '#059669' },
    { name: 'Total Expenses', value: expense, color: '#e11d48' },
  ];

  return (
    <div className="relative h-72 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <PieChart>
          <Pie
            data={data}
            cx="50%"
            cy="46%"
            innerRadius={64}
            outerRadius={94}
            paddingAngle={3}
            dataKey="value"
          >
            {data.map((entry) => (
              <Cell key={entry.name} fill={entry.color} />
            ))}
          </Pie>
          <Tooltip formatter={(val) => formatCurrency(val)} />
          <Legend verticalAlign="bottom" height={32} />
        </PieChart>
      </ResponsiveContainer>
      <div className="pointer-events-none absolute inset-x-0 top-[42%] flex -translate-y-1/2 flex-col items-center">
        <span className="text-xs font-medium text-slate-400">Net Balance</span>
        <span
          className={`text-base font-bold ${
            Number(totalBalance) >= 0 ? 'text-slate-900' : 'text-rose-600'
          }`}
        >
          {formatCurrency(totalBalance, true)}
        </span>
      </div>
    </div>
  );
}

export function MonthlyComparisonBarChart({ data = [] }) {
  const hasAny = data.some((d) => Number(d.income) > 0 || Number(d.expense) > 0);
  if (!hasAny) {
    return <NoChartData message="Monthly comparison appears once transactions are recorded." />;
  }

  return (
    <div className="h-72 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 10, right: 12, left: 0, bottom: 4 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
          <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#64748b' }} />
          <YAxis tickFormatter={(v) => formatCurrency(v, true)} tick={{ fontSize: 11, fill: '#64748b' }} width={72} />
          <Tooltip formatter={(val) => formatCurrency(val)} />
          <Legend />
          <Bar dataKey="income" name="Income" fill="#059669" radius={[6, 6, 0, 0]} />
          <Bar dataKey="expense" name="Expenses" fill="#e11d48" radius={[6, 6, 0, 0]} />
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function TrendLineChart({ data = [], dataKey = 'income', label = 'Income', color = '#059669', emptyMessage }) {
  if (!data.length) {
    return <NoChartData message={emptyMessage || `No ${label.toLowerCase()} trend data in the last 30 days.`} />;
  }

  return (
    <div className="h-64 w-full">
      <ResponsiveContainer width="100%" height="100%">
        <LineChart data={data} margin={{ top: 10, right: 16, left: 0, bottom: 4 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" />
          <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#64748b' }} />
          <YAxis tickFormatter={(v) => formatCurrency(v, true)} tick={{ fontSize: 11, fill: '#64748b' }} width={72} />
          <Tooltip formatter={(val) => formatCurrency(val)} />
          <Legend />
          <Line
            type="monotone"
            dataKey={dataKey}
            name={label}
            stroke={color}
            strokeWidth={2.5}
            dot={{ r: 4, fill: color }}
            activeDot={{ r: 6 }}
          />
        </LineChart>
      </ResponsiveContainer>
    </div>
  );
}

export function CategoryBreakdownChart({ items = [], emptyMessage = 'No category breakdown available.' }) {
  if (!items.length) {
    return <NoChartData message={emptyMessage} />;
  }

  const chartData = items.map((item) => ({
    name: `${item.categoryIcon} ${item.categoryName}`,
    value: Number(item.totalAmount),
    percentage: item.percentage,
  }));

  return (
    <div className="grid grid-cols-1 items-center gap-4 sm:grid-cols-2">
      <div className="h-60 w-full">
        <ResponsiveContainer width="100%" height="100%">
          <PieChart>
            <Pie
              data={chartData}
              cx="50%"
              cy="50%"
              innerRadius={48}
              outerRadius={80}
              paddingAngle={2}
              dataKey="value"
            >
              {chartData.map((entry, idx) => (
                <Cell key={entry.name} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
              ))}
            </Pie>
            <Tooltip formatter={(val) => formatCurrency(val)} />
          </PieChart>
        </ResponsiveContainer>
      </div>
      <div className="space-y-2.5">
        {items.slice(0, 6).map((item, idx) => (
          <div key={item.categoryId} className="flex items-center justify-between text-sm">
            <div className="flex min-w-0 items-center gap-2">
              <span
                className="h-3 w-3 shrink-0 rounded-full"
                style={{ backgroundColor: CHART_COLORS[idx % CHART_COLORS.length] }}
              />
              <span className="truncate text-slate-700">
                {item.categoryIcon} {item.categoryName}
              </span>
            </div>
            <div className="shrink-0 pl-3 text-right">
              <span className="font-semibold text-slate-900">{formatCurrency(item.totalAmount)}</span>
              <span className="ml-1.5 text-xs text-slate-400">({item.percentage}%)</span>
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
