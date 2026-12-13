import { useEffect, useState } from 'react';
import Modal from '../common/Modal';
import { getTodayIsoDate } from '../../utils/formatters';

export default function TransactionModalForm({
  isOpen,
  onClose,
  onSubmit,
  typeLabel,
  categories = [],
  initialData = null,
  submitting = false,
}) {
  const [name, setName] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [amount, setAmount] = useState('');
  const [date, setDate] = useState(getTodayIsoDate());
  const [description, setDescription] = useState('');
  const [formError, setFormError] = useState('');

  useEffect(() => {
    if (!isOpen) return;
    if (initialData) {
      setName(initialData.name || '');
      setCategoryId(String(initialData.categoryId || ''));
      setAmount(String(initialData.amount || ''));
      setDate(initialData.date || getTodayIsoDate());
      setDescription(initialData.description || '');
    } else {
      setName('');
      setCategoryId(categories[0]?.id ? String(categories[0].id) : '');
      setAmount('');
      setDate(getTodayIsoDate());
      setDescription('');
    }
    setFormError('');
  }, [isOpen, initialData, categories]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!name.trim()) {
      setFormError(`Please enter a ${typeLabel.toLowerCase()} title.`);
      return;
    }
    if (!categoryId) {
      setFormError('Please select a category.');
      return;
    }
    const numericAmount = Number(amount);
    if (!amount || Number.isNaN(numericAmount) || numericAmount <= 0) {
      setFormError('Amount must be greater than zero.');
      return;
    }
    if (!date) {
      setFormError('Please choose a valid date.');
      return;
    }

    setFormError('');
    await onSubmit({
      name: name.trim(),
      categoryId: Number(categoryId),
      amount: numericAmount,
      date,
      description: description.trim() || null,
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={initialData ? `Edit ${typeLabel}` : `Add ${typeLabel}`}
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        {formError && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
            {formError}
          </div>
        )}

        <div>
          <label htmlFor="tx-name" className="mb-1.5 block text-sm font-medium text-slate-700">
            {typeLabel === 'Income' ? 'Income Source / Title' : 'Expense Title'}
          </label>
          <input
            id="tx-name"
            type="text"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder={typeLabel === 'Income' ? 'e.g., Monthly Salary' : 'e.g., Grocery Run'}
            maxLength={150}
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
            required
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label htmlFor="tx-category" className="mb-1.5 block text-sm font-medium text-slate-700">
              Category
            </label>
            <select
              id="tx-category"
              value={categoryId}
              onChange={(e) => setCategoryId(e.target.value)}
              className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
              required
            >
              <option value="">Select category</option>
              {categories.map((cat) => (
                <option key={cat.id} value={cat.id}>
                  {cat.icon} {cat.name}
                </option>
              ))}
            </select>
          </div>

          <div>
            <label htmlFor="tx-amount" className="mb-1.5 block text-sm font-medium text-slate-700">
              Amount (INR)
            </label>
            <input
              id="tx-amount"
              type="number"
              step="0.01"
              min="0.01"
              value={amount}
              onChange={(e) => setAmount(e.target.value)}
              placeholder="0.00"
              className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
              required
            />
          </div>
        </div>

        <div>
          <label htmlFor="tx-date" className="mb-1.5 block text-sm font-medium text-slate-700">
            Date
          </label>
          <input
            id="tx-date"
            type="date"
            value={date}
            onChange={(e) => setDate(e.target.value)}
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
            required
          />
        </div>

        <div>
          <label htmlFor="tx-description" className="mb-1.5 block text-sm font-medium text-slate-700">
            Description (optional)
          </label>
          <textarea
            id="tx-description"
            rows={3}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            maxLength={500}
            placeholder="Add notes or context..."
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
          />
        </div>

        <div className="flex justify-end gap-3 pt-2">
          <button
            type="button"
            onClick={onClose}
            className="rounded-xl border border-slate-200 px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={submitting}
            className="rounded-xl bg-emerald-600 px-5 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700 disabled:opacity-50"
          >
            {submitting ? 'Saving...' : initialData ? 'Save Changes' : `Add ${typeLabel}`}
          </button>
        </div>
      </form>
    </Modal>
  );
}
