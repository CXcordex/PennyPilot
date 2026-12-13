import { ArrowDownRight, ArrowUpRight, Wallet } from 'lucide-react';
import { formatCurrency } from '../../utils/formatters';

export default function SummaryCards({ totalBalance, totalIncome, totalExpense }) {
  const cards = [
    {
      title: 'Total Available Balance',
      value: formatCurrency(totalBalance),
      icon: Wallet,
      iconBg: 'bg-slate-900 text-emerald-400',
      valueColor: Number(totalBalance) >= 0 ? 'text-slate-900' : 'text-rose-600',
      subtitle: 'Income minus expenditure',
    },
    {
      title: 'Total Income',
      value: formatCurrency(totalIncome),
      icon: ArrowUpRight,
      iconBg: 'bg-emerald-50 text-emerald-600',
      valueColor: 'text-emerald-700',
      subtitle: 'Cumulative earnings',
    },
    {
      title: 'Total Expenditure',
      value: formatCurrency(totalExpense),
      icon: ArrowDownRight,
      iconBg: 'bg-rose-50 text-rose-600',
      valueColor: 'text-rose-600',
      subtitle: 'Cumulative spending',
    },
  ];

  return (
    <div className="grid grid-cols-1 gap-4 md:grid-cols-3">
      {cards.map((card) => {
        const Icon = card.icon;
        return (
          <div
            key={card.title}
            className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs transition hover:shadow-sm"
          >
            <div className="flex items-start justify-between gap-4">
              <div>
                <p className="text-sm font-medium text-slate-500">{card.title}</p>
                <p className={`mt-2 text-2xl font-bold tracking-tight ${card.valueColor}`}>
                  {card.value}
                </p>
                <p className="mt-1 text-xs text-slate-400">{card.subtitle}</p>
              </div>
              <div className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl ${card.iconBg}`}>
                <Icon className="h-5 w-5" />
              </div>
            </div>
          </div>
        );
      })}
    </div>
  );
}
