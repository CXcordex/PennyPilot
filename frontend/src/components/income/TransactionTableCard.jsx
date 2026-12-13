import { Eye, Pencil, Trash2 } from 'lucide-react';
import { formatCurrency, formatDate } from '../../utils/formatters';
import { EmptyState } from '../common/EmptyState';

export default function TransactionTableCard({
  items = [],
  typeLabel,
  emptyIcon,
  onAddClick,
  onView,
  onEdit,
  onDelete,
}) {
  if (items.length === 0) {
    return (
      <EmptyState
        icon={emptyIcon}
        title={`No ${typeLabel.toLowerCase()} records found`}
        description={`Start tracking your ${typeLabel.toLowerCase()}s or adjust your active filters.`}
        action={
          onAddClick && (
            <button
              type="button"
              onClick={onAddClick}
              className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700"
            >
              Add {typeLabel}
            </button>
          )
        }
      />
    );
  }

  return (
    <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xs">
      <div className="divide-y divide-slate-100">
        {items.map((item) => {
          const isIncome = item.type === 'INCOME';
          return (
            <div
              key={`${item.type}-${item.id}`}
              className="flex flex-col justify-between gap-3 px-5 py-4 transition hover:bg-slate-50/80 sm:flex-row sm:items-center"
            >
              <div className="flex min-w-0 items-center gap-3.5">
                <div className="flex h-11 w-11 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-xl">
                  {item.categoryIcon || (isIncome ? '💰' : '🧾')}
                </div>
                <div className="min-w-0">
                  <div className="flex flex-wrap items-center gap-2">
                    <h4 className="truncate text-sm font-semibold text-slate-900">{item.name}</h4>
                    <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-600">
                      {item.categoryName}
                    </span>
                  </div>
                  <p className="mt-0.5 text-xs text-slate-500">
                    {formatDate(item.date)}
                    {item.description ? ` · ${item.description}` : ''}
                  </p>
                </div>
              </div>

              <div className="flex items-center justify-between gap-4 sm:justify-end">
                <span
                  className={`text-base font-bold ${
                    isIncome ? 'text-emerald-600' : 'text-rose-600'
                  }`}
                >
                  {isIncome ? '+' : '-'}
                  {formatCurrency(item.amount)}
                </span>
                <div className="flex items-center gap-1">
                  {onView && (
                    <button
                      type="button"
                      onClick={() => onView(item)}
                      className="rounded-lg p-2 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
                      aria-label={`View ${item.name}`}
                      title="View details"
                    >
                      <Eye className="h-4 w-4" />
                    </button>
                  )}
                  {onEdit && (
                    <button
                      type="button"
                      onClick={() => onEdit(item)}
                      className="rounded-lg p-2 text-slate-400 transition hover:bg-emerald-50 hover:text-emerald-600"
                      aria-label={`Edit ${item.name}`}
                      title="Edit"
                    >
                      <Pencil className="h-4 w-4" />
                    </button>
                  )}
                  {onDelete && (
                    <button
                      type="button"
                      onClick={() => onDelete(item)}
                      className="rounded-lg p-2 text-slate-400 transition hover:bg-rose-50 hover:text-rose-600"
                      aria-label={`Delete ${item.name}`}
                      title="Delete"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  )}
                </div>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
