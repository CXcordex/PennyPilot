import { useCallback, useEffect, useState } from 'react';
import { ChevronLeft, ChevronRight, RotateCcw, Search, SlidersHorizontal } from 'lucide-react';
import toast from 'react-hot-toast';
import { categoryApi, transactionApi } from '../services/endpoints';
import { extractErrorMessage, formatCurrency, formatDate } from '../utils/formatters';
import ReportActions from '../components/common/ReportActions';
import { EmptyState, SkeletonCard } from '../components/common/EmptyState';

export default function TransactionsPage() {
  const [categories, setCategories] = useState([]);
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(true);

  const [type, setType] = useState('ALL');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [keyword, setKeyword] = useState('');
  const [minAmount, setMinAmount] = useState('');
  const [maxAmount, setMaxAmount] = useState('');
  const [sortBy, setSortBy] = useState('date');
  const [sortDir, setSortDir] = useState('desc');
  const [page, setPage] = useState(0);
  const size = 10;

  useEffect(() => {
    categoryApi
      .list()
      .then(setCategories)
      .catch(() => {});
  }, []);

  const fetchTransactions = useCallback(async () => {
    if (startDate && endDate && startDate > endDate) {
      toast.error('Start date cannot be after end date.');
      return;
    }
    if (minAmount && maxAmount && Number(minAmount) > Number(maxAmount)) {
      toast.error('Minimum amount cannot exceed maximum amount.');
      return;
    }

    setLoading(true);
    try {
      const params = { type, sortBy, sortDir, page, size };
      if (startDate) params.startDate = startDate;
      if (endDate) params.endDate = endDate;
      if (categoryId) params.categoryId = Number(categoryId);
      if (keyword.trim()) params.keyword = keyword.trim();
      if (minAmount !== '') params.minAmount = Number(minAmount);
      if (maxAmount !== '') params.maxAmount = Number(maxAmount);

      const data = await transactionApi.filter(params);
      setResult(data);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to filter transactions.'));
    } finally {
      setLoading(false);
    }
  }, [type, startDate, endDate, categoryId, keyword, minAmount, maxAmount, sortBy, sortDir, page]);

  useEffect(() => {
    fetchTransactions();
  }, [fetchTransactions]);

  const resetFilters = () => {
    setType('ALL');
    setStartDate('');
    setEndDate('');
    setCategoryId('');
    setKeyword('');
    setMinAmount('');
    setMaxAmount('');
    setSortBy('date');
    setSortDir('desc');
    setPage(0);
  };

  const visibleCategories =
    type === 'ALL' ? categories : categories.filter((c) => c.type === type);

  const reportType = type === 'INCOME' ? 'income' : type === 'EXPENSE' ? 'expense' : 'combined';

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            Transactions &amp; Filters
          </h1>
          <p className="mt-1 text-sm text-slate-500">
            Search, filter, sort, and export your full financial ledger.
          </p>
        </div>
        <ReportActions
          reportType={reportType}
          filterParams={{ startDate, endDate, categoryId, keyword }}
        />
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
          <div className="relative">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={keyword}
              onChange={(e) => {
                setKeyword(e.target.value);
                setPage(0);
              }}
              placeholder="Search by name or note..."
              aria-label="Search transactions"
              className="w-full rounded-xl border border-slate-200 py-2 pl-9 pr-3 text-sm outline-none focus:border-emerald-500"
            />
          </div>

          <select
            value={type}
            onChange={(e) => {
              setType(e.target.value);
              setCategoryId('');
              setPage(0);
            }}
            aria-label="Transaction type"
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-emerald-500"
          >
            <option value="ALL">All Transactions</option>
            <option value="INCOME">Income Only</option>
            <option value="EXPENSE">Expenses Only</option>
          </select>

          <select
            value={categoryId}
            onChange={(e) => {
              setCategoryId(e.target.value);
              setPage(0);
            }}
            aria-label="Category filter"
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-emerald-500"
          >
            <option value="">All Categories</option>
            {visibleCategories.map((cat) => (
              <option key={cat.id} value={cat.id}>
                {cat.icon} {cat.name}
              </option>
            ))}
          </select>

          <select
            value={`${sortBy}:${sortDir}`}
            onChange={(e) => {
              const [field, dir] = e.target.value.split(':');
              setSortBy(field);
              setSortDir(dir);
              setPage(0);
            }}
            aria-label="Sort transactions"
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-emerald-500"
          >
            <option value="date:desc">Newest first</option>
            <option value="date:asc">Oldest first</option>
            <option value="amount:desc">Amount: High to Low</option>
            <option value="amount:asc">Amount: Low to High</option>
          </select>

          <input
            type="date"
            value={startDate}
            onChange={(e) => {
              setStartDate(e.target.value);
              setPage(0);
            }}
            aria-label="Start date"
            className="rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-emerald-500"
          />

          <input
            type="date"
            value={endDate}
            onChange={(e) => {
              setEndDate(e.target.value);
              setPage(0);
            }}
            aria-label="End date"
            className="rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-emerald-500"
          />

          <input
            type="number"
            min="0"
            step="0.01"
            value={minAmount}
            onChange={(e) => {
              setMinAmount(e.target.value);
              setPage(0);
            }}
            placeholder="Min amount (₹)"
            aria-label="Minimum amount"
            className="rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-emerald-500"
          />

          <div className="flex gap-2">
            <input
              type="number"
              min="0"
              step="0.01"
              value={maxAmount}
              onChange={(e) => {
                setMaxAmount(e.target.value);
                setPage(0);
              }}
              placeholder="Max amount (₹)"
              aria-label="Maximum amount"
              className="w-full rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-emerald-500"
            />
            <button
              type="button"
              onClick={resetFilters}
              className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 px-3 py-2 text-sm font-medium text-slate-600 transition hover:bg-slate-50"
              title="Reset filters"
              aria-label="Reset filters"
            >
              <RotateCcw className="h-4 w-4" />
            </button>
          </div>
        </div>

        {result && (
          <div className="mt-4 flex flex-wrap items-center gap-4 border-t border-slate-100 pt-4 text-xs text-slate-600">
            <span>
              Matching records: <strong className="text-slate-900">{result.totalElements}</strong>
            </span>
            <span>
              Filtered Income:{' '}
              <strong className="text-emerald-600">{formatCurrency(result.totalIncome)}</strong>
            </span>
            <span>
              Filtered Expenses:{' '}
              <strong className="text-rose-600">{formatCurrency(result.totalExpense)}</strong>
            </span>
            <span>
              Net Total:{' '}
              <strong className="text-slate-900">{formatCurrency(result.netTotal)}</strong>
            </span>
          </div>
        )}
      </div>

      {loading ? (
        <SkeletonCard rows={6} />
      ) : !result?.items?.length ? (
        <EmptyState
          icon={SlidersHorizontal}
          title="No matching transactions"
          description="Try broadening your date range, amount bounds, or keyword filters."
          action={
            <button
              type="button"
              onClick={resetFilters}
              className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700"
            >
              Reset All Filters
            </button>
          }
        />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xs">
          <div className="divide-y divide-slate-100">
            {result.items.map((item) => {
              const isIncome = item.type === 'INCOME';
              return (
                <div
                  key={`${item.type}-${item.id}`}
                  className="flex flex-col justify-between gap-2 px-5 py-4 sm:flex-row sm:items-center"
                >
                  <div className="flex min-w-0 items-center gap-3.5">
                    <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-lg">
                      {item.categoryIcon}
                    </div>
                    <div className="min-w-0">
                      <div className="flex flex-wrap items-center gap-2">
                        <span className="truncate text-sm font-semibold text-slate-900">
                          {item.name}
                        </span>
                        <span
                          className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                            isIncome
                              ? 'bg-emerald-50 text-emerald-700'
                              : 'bg-rose-50 text-rose-700'
                          }`}
                        >
                          {item.type}
                        </span>
                        <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                          {item.categoryName}
                        </span>
                      </div>
                      <p className="mt-0.5 text-xs text-slate-500">
                        {formatDate(item.date)}
                        {item.description ? ` · ${item.description}` : ''}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`shrink-0 text-base font-bold ${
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

          {result.totalPages > 1 && (
            <div className="flex items-center justify-between border-t border-slate-100 px-5 py-3 text-sm">
              <span className="text-slate-500">
                Page {result.page + 1} of {result.totalPages}
              </span>
              <div className="flex items-center gap-2">
                <button
                  type="button"
                  disabled={result.page <= 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                >
                  <ChevronLeft className="h-4 w-4" />
                  Previous
                </button>
                <button
                  type="button"
                  disabled={result.page + 1 >= result.totalPages}
                  onClick={() => setPage((p) => p + 1)}
                  className="inline-flex items-center gap-1 rounded-lg border border-slate-200 px-3 py-1.5 text-xs font-medium text-slate-700 hover:bg-slate-50 disabled:opacity-40"
                >
                  Next
                  <ChevronRight className="h-4 w-4" />
                </button>
              </div>
            </div>
          )}
        </div>
      )}
    </div>
  );
}
