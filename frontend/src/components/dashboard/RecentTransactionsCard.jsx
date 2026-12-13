import { Link } from 'react-router-dom';
import { ArrowRight } from 'lucide-react';
import { formatCurrency, formatDate } from '../../utils/formatters';

export default function RecentTransactionsCard({
  title,
  items = [],
  viewAllPath = '/transactions',
  emptyText = 'No transactions recorded yet.',
}) {
  return (
    <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
      <div className="mb-4 flex items-center justify-between">
        <h3 className="text-base font-semibold text-slate-900">{title}</h3>
        <Link
          to={viewAllPath}
          className="inline-flex items-center gap-1 text-xs font-semibold text-emerald-600 hover:text-emerald-700"
        >
          <span>View all</span>
          <ArrowRight className="h-3.5 w-3.5" />
        </Link>
      </div>

      {items.length === 0 ? (
        <p className="py-8 text-center text-sm text-slate-400">{emptyText}</p>
      ) : (
        <div className="divide-y divide-slate-100">
          {items.map((item) => {
            const isIncome = item.type === 'INCOME';
            return (
              <div key={`${item.type}-${item.id}`} className="flex items-center justify-between gap-3 py-3">
                <div className="flex min-w-0 items-center gap-3">
                  <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-lg">
                    {item.categoryIcon || (isIncome ? '💰' : '🧾')}
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-slate-900">{item.name}</p>
                    <p className="truncate text-xs text-slate-500">
                      {item.categoryName} · {formatDate(item.date)}
                    </p>
                  </div>
                </div>
                <span
                  className={`shrink-0 text-sm font-bold ${
                    isIncome ? 'text-emerald-600' : 'text-rose-600'
                  }`}
                >
                  {isIncome ? '+' : '-'}
                  {formatCurrency(item.amount)}
                </span>
              </div>
            );
          })}
        </div>
      )}
    </div>
  );
}
