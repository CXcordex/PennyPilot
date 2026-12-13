import { useCallback, useEffect, useMemo, useState } from 'react';
import { Plus, RotateCcw, Search } from 'lucide-react';
import toast from 'react-hot-toast';
import { categoryApi } from '../../services/endpoints';
import { extractErrorMessage, formatCurrency, formatDate } from '../../utils/formatters';
import ReportActions from '../common/ReportActions';
import Modal from '../common/Modal';
import ConfirmDialog from '../common/ConfirmDialog';
import { SkeletonCard } from '../common/EmptyState';
import { TrendLineChart } from '../charts/FinancialCharts';
import TransactionModalForm from './TransactionModalForm';
import TransactionTableCard from './TransactionTableCard';

export default function TransactionLedgerPage({
  type,
  typeLabel,
  pageTitle,
  pageSubtitle,
  api,
  icon,
  accentColor,
}) {
  const [items, setItems] = useState([]);
  const [categories, setCategories] = useState([]);
  const [loading, setLoading] = useState(true);

  const [keyword, setKeyword] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [startDate, setStartDate] = useState('');
  const [endDate, setEndDate] = useState('');
  const [sortBy, setSortBy] = useState('date');
  const [sortDir, setSortDir] = useState('desc');

  const [modalOpen, setModalOpen] = useState(false);
  const [editingItem, setEditingItem] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [viewingItem, setViewingItem] = useState(null);
  const [deletingItem, setDeletingItem] = useState(null);
  const [deleting, setDeleting] = useState(false);

  const loadData = useCallback(async () => {
    setLoading(true);
    try {
      const params = { sortBy, sortDir };
      if (keyword.trim()) params.keyword = keyword.trim();
      if (categoryId) params.categoryId = Number(categoryId);
      if (startDate) params.startDate = startDate;
      if (endDate) params.endDate = endDate;

      const [records, cats] = await Promise.all([api.list(params), categoryApi.list(type)]);
      setItems(records);
      setCategories(cats);
    } catch (err) {
      toast.error(extractErrorMessage(err, `Failed to load ${typeLabel.toLowerCase()} records.`));
    } finally {
      setLoading(false);
    }
  }, [api, type, typeLabel, keyword, categoryId, startDate, endDate, sortBy, sortDir]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const totalAmount = useMemo(
    () => items.reduce((sum, item) => sum + Number(item.amount || 0), 0),
    [items]
  );

  const trendData = useMemo(() => {
    const grouped = new Map();
    [...items]
      .sort((a, b) => a.date.localeCompare(b.date))
      .forEach((item) => {
        grouped.set(item.date, (grouped.get(item.date) || 0) + Number(item.amount || 0));
      });
    return Array.from(grouped.entries()).map(([date, total]) => ({
      label: formatDate(date),
      date,
      amount: total,
    }));
  }, [items]);

  const handleSave = async (payload) => {
    setSubmitting(true);
    try {
      if (editingItem) {
        await api.update(editingItem.id, payload);
        toast.success(`${typeLabel} updated`);
      } else {
        await api.create(payload);
        toast.success(`${typeLabel} added`);
      }
      setModalOpen(false);
      setEditingItem(null);
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err, `Failed to save ${typeLabel.toLowerCase()}.`));
    } finally {
      setSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deletingItem) return;
    setDeleting(true);
    try {
      await api.remove(deletingItem.id);
      toast.success(`${typeLabel} deleted`);
      setDeletingItem(null);
      await loadData();
    } catch (err) {
      toast.error(extractErrorMessage(err, `Failed to delete ${typeLabel.toLowerCase()}.`));
    } finally {
      setDeleting(false);
    }
  };

  const resetFilters = () => {
    setKeyword('');
    setCategoryId('');
    setStartDate('');
    setEndDate('');
    setSortBy('date');
    setSortDir('desc');
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">{pageTitle}</h1>
          <p className="mt-1 text-sm text-slate-500">{pageSubtitle}</p>
        </div>
        <div className="flex flex-wrap items-center gap-2.5">
          <ReportActions
            reportType={type.toLowerCase()}
            filterParams={{ keyword, categoryId, startDate, endDate }}
            compact
          />
          <button
            type="button"
            onClick={() => {
              setEditingItem(null);
              setModalOpen(true);
            }}
            className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white shadow-xs transition hover:bg-emerald-700"
          >
            <Plus className="h-4 w-4" />
            <span>Add {typeLabel}</span>
          </button>
        </div>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="rounded-2xl border border-slate-200 bg-white p-5 shadow-2xs lg:col-span-2">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-900">{typeLabel} Trend</h2>
            <span className="text-xs font-medium text-slate-500">{items.length} record(s)</span>
          </div>
          <TrendLineChart
            data={trendData}
            dataKey="amount"
            label={typeLabel}
            color={accentColor}
            emptyMessage={`Add ${typeLabel.toLowerCase()} entries to visualize your trend.`}
          />
        </div>

        <div className="flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-6 shadow-2xs">
          <div>
            <p className="text-sm font-medium text-slate-500">Filtered {typeLabel} Total</p>
            <p
              className={`mt-2 text-3xl font-extrabold tracking-tight ${
                type === 'INCOME' ? 'text-emerald-700' : 'text-rose-600'
              }`}
            >
              {formatCurrency(totalAmount)}
            </p>
            <p className="mt-1 text-xs text-slate-400">Across {items.length} matching entries</p>
          </div>

          <div className="mt-6 space-y-2 border-t border-slate-100 pt-4 text-xs text-slate-500">
            <div className="flex justify-between">
              <span>Categories available</span>
              <span className="font-semibold text-slate-700">{categories.length}</span>
            </div>
            <div className="flex justify-between">
              <span>Average entry</span>
              <span className="font-semibold text-slate-700">
                {items.length ? formatCurrency(totalAmount / items.length) : '₹0.00'}
              </span>
            </div>
          </div>
        </div>
      </div>

      <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-2xs">
        <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-6">
          <div className="relative lg:col-span-2">
            <Search className="pointer-events-none absolute left-3 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
            <input
              type="text"
              value={keyword}
              onChange={(e) => setKeyword(e.target.value)}
              placeholder={`Search ${typeLabel.toLowerCase()}s...`}
              aria-label={`Search ${typeLabel.toLowerCase()}s`}
              className="w-full rounded-xl border border-slate-200 py-2 pl-9 pr-3 text-sm outline-none focus:border-emerald-500"
            />
          </div>

          <select
            value={categoryId}
            onChange={(e) => setCategoryId(e.target.value)}
            aria-label="Filter by category"
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-emerald-500"
          >
            <option value="">All Categories</option>
            {categories.map((c) => (
              <option key={c.id} value={c.id}>
                {c.icon} {c.name}
              </option>
            ))}
          </select>

          <input
            type="date"
            value={startDate}
            onChange={(e) => setStartDate(e.target.value)}
            aria-label="Start date"
            className="rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-emerald-500"
          />

          <input
            type="date"
            value={endDate}
            onChange={(e) => setEndDate(e.target.value)}
            aria-label="End date"
            className="rounded-xl border border-slate-200 px-3 py-2 text-sm outline-none focus:border-emerald-500"
          />

          <div className="flex gap-2">
            <select
              value={`${sortBy}:${sortDir}`}
              onChange={(e) => {
                const [field, dir] = e.target.value.split(':');
                setSortBy(field);
                setSortDir(dir);
              }}
              aria-label="Sort records"
              className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-emerald-500"
            >
              <option value="date:desc">Newest first</option>
              <option value="date:asc">Oldest first</option>
              <option value="amount:desc">Highest amount</option>
              <option value="amount:asc">Lowest amount</option>
            </select>
            <button
              type="button"
              onClick={resetFilters}
              title="Reset filters"
              aria-label="Reset filters"
              className="rounded-xl border border-slate-200 px-3 py-2 text-slate-600 transition hover:bg-slate-50"
            >
              <RotateCcw className="h-4 w-4" />
            </button>
          </div>
        </div>
      </div>

      {loading ? (
        <SkeletonCard rows={5} />
      ) : (
        <TransactionTableCard
          items={items}
          typeLabel={typeLabel}
          emptyIcon={icon}
          onAddClick={() => {
            setEditingItem(null);
            setModalOpen(true);
          }}
          onView={setViewingItem}
          onEdit={(item) => {
            setEditingItem(item);
            setModalOpen(true);
          }}
          onDelete={setDeletingItem}
        />
      )}

      <TransactionModalForm
        isOpen={modalOpen}
        onClose={() => {
          setModalOpen(false);
          setEditingItem(null);
        }}
        onSubmit={handleSave}
        typeLabel={typeLabel}
        categories={categories}
        initialData={editingItem}
        submitting={submitting}
      />

      <Modal
        isOpen={Boolean(viewingItem)}
        onClose={() => setViewingItem(null)}
        title={`${typeLabel} Details`}
        maxWidth="max-w-md"
      >
        {viewingItem && (
          <div className="space-y-3 text-sm">
            <div className="flex items-center gap-3 rounded-xl bg-slate-50 p-3.5">
              <span className="text-2xl">{viewingItem.categoryIcon}</span>
              <div>
                <p className="font-semibold text-slate-900">{viewingItem.name}</p>
                <p className="text-xs text-slate-500">{viewingItem.categoryName}</p>
              </div>
            </div>
            <div className="flex justify-between border-b border-slate-100 py-2">
              <span className="text-slate-500">Amount</span>
              <span
                className={`font-bold ${
                  type === 'INCOME' ? 'text-emerald-600' : 'text-rose-600'
                }`}
              >
                {formatCurrency(viewingItem.amount)}
              </span>
            </div>
            <div className="flex justify-between border-b border-slate-100 py-2">
              <span className="text-slate-500">Date</span>
              <span className="font-medium text-slate-800">{formatDate(viewingItem.date)}</span>
            </div>
            <div className="py-1">
              <span className="block text-slate-500">Description</span>
              <p className="mt-1 text-slate-800">
                {viewingItem.description || 'No description provided.'}
              </p>
            </div>
          </div>
        )}
      </Modal>

      <ConfirmDialog
        isOpen={Boolean(deletingItem)}
        onClose={() => setDeletingItem(null)}
        onConfirm={handleDelete}
        title={`Delete ${typeLabel}`}
        message={`Are you sure you want to delete "${deletingItem?.name}" (${formatCurrency(
          deletingItem?.amount
        )})?`}
        loading={deleting}
      />
    </div>
  );
}
