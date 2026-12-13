import { useEffect, useState } from 'react';
import Modal from '../common/Modal';
import EmojiPickerField from '../common/EmojiPickerField';

export default function CategoryModalForm({
  isOpen,
  onClose,
  onSubmit,
  initialData = null,
  submitting = false,
}) {
  const [name, setName] = useState('');
  const [type, setType] = useState('EXPENSE');
  const [icon, setIcon] = useState('🏷️');
  const [error, setError] = useState('');

  useEffect(() => {
    if (!isOpen) return;
    if (initialData) {
      setName(initialData.name || '');
      setType(initialData.type || 'EXPENSE');
      setIcon(initialData.icon || '🏷️');
    } else {
      setName('');
      setType('EXPENSE');
      setIcon('🏷️');
    }
    setError('');
  }, [isOpen, initialData]);

  const handleSubmit = async (e) => {
    e.preventDefault();
    if (!name.trim() || name.trim().length < 2) {
      setError('Category name must be at least 2 characters.');
      return;
    }
    if (!icon.trim()) {
      setError('Please select a category icon.');
      return;
    }
    setError('');
    await onSubmit({
      name: name.trim(),
      type,
      icon: icon.trim(),
    });
  };

  return (
    <Modal
      isOpen={isOpen}
      onClose={onClose}
      title={initialData ? 'Edit Category' : 'Add Category'}
      maxWidth="max-w-md"
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        {error && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
            {error}
          </div>
        )}

        <div>
          <label className="mb-1.5 block text-sm font-medium text-slate-700">Icon</label>
          <EmojiPickerField value={icon} onChange={setIcon} />
        </div>

        <div>
          <label htmlFor="cat-name" className="mb-1.5 block text-sm font-medium text-slate-700">
            Category Name
          </label>
          <input
            id="cat-name"
            type="text"
            value={name}
            onChange={(e) => setName(e.target.value)}
            placeholder="e.g., Freelancing, Rent, Groceries"
            maxLength={80}
            className="w-full rounded-xl border border-slate-200 px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
            required
          />
        </div>

        <div>
          <label htmlFor="cat-type" className="mb-1.5 block text-sm font-medium text-slate-700">
            Category Type
          </label>
          <select
            id="cat-type"
            value={type}
            onChange={(e) => setType(e.target.value)}
            disabled={Boolean(initialData && initialData.transactionCount > 0)}
            className="w-full rounded-xl border border-slate-200 bg-white px-3.5 py-2.5 text-sm text-slate-900 outline-none transition focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20 disabled:bg-slate-100"
          >
            <option value="INCOME">Income</option>
            <option value="EXPENSE">Expense</option>
          </select>
          {initialData && initialData.transactionCount > 0 && (
            <p className="mt-1 text-xs text-slate-400">
              Type is locked because {initialData.transactionCount} transaction(s) use this category.
            </p>
          )}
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
            {submitting ? 'Saving...' : initialData ? 'Save Changes' : 'Create Category'}
          </button>
        </div>
      </form>
    </Modal>
  );
}
