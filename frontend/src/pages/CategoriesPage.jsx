import { useCallback, useEffect, useState } from 'react';
import { Pencil, Plus, Tags, Trash2 } from 'lucide-react';
import toast from 'react-hot-toast';
import { categoryApi } from '../services/endpoints';
import { extractErrorMessage } from '../utils/formatters';
import CategoryModalForm from '../components/category/CategoryModalForm';
import ConfirmDialog from '../components/common/ConfirmDialog';
import { EmptyState, SkeletonCard } from '../components/common/EmptyState';

export default function CategoriesPage() {
  const [categories, setCategories] = useState([]);
  const [activeFilter, setActiveFilter] = useState('ALL');
  const [loading, setLoading] = useState(true);

  const [modalOpen, setModalOpen] = useState(false);
  const [editingCategory, setEditingCategory] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const [deletingCategory, setDeletingCategory] = useState(null);
  const [reassignTargetId, setReassignTargetId] = useState('');
  const [deleting, setDeleting] = useState(false);

  const loadCategories = useCallback(async () => {
    setLoading(true);
    try {
      const data = await categoryApi.list(activeFilter === 'ALL' ? undefined : activeFilter);
      setCategories(data);
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to load categories.'));
    } finally {
      setLoading(false);
    }
  }, [activeFilter]);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  const handleSave = async (payload) => {
    setSubmitting(true);
    try {
      if (editingCategory) {
        await categoryApi.update(editingCategory.id, payload);
        toast.success('Category updated');
      } else {
        await categoryApi.create(payload);
        toast.success('Category created');
      }
      setModalOpen(false);
      setEditingCategory(null);
      await loadCategories();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Could not save category.'));
    } finally {
      setSubmitting(false);
    }
  };

  const openDeleteDialog = (cat) => {
    setDeletingCategory(cat);
    const sameTypeAlternatives = categories.filter(
      (c) => c.type === cat.type && c.id !== cat.id
    );
    setReassignTargetId(sameTypeAlternatives[0]?.id ? String(sameTypeAlternatives[0].id) : '');
  };

  const handleDelete = async () => {
    if (!deletingCategory) return;
    setDeleting(true);
    try {
      const needsReassign = deletingCategory.transactionCount > 0;
      await categoryApi.remove(
        deletingCategory.id,
        needsReassign && reassignTargetId ? Number(reassignTargetId) : undefined
      );
      toast.success('Category deleted');
      setDeletingCategory(null);
      await loadCategories();
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to delete category.'));
    } finally {
      setDeleting(false);
    }
  };

  const sameTypeAlternatives = deletingCategory
    ? categories.filter((c) => c.type === deletingCategory.type && c.id !== deletingCategory.id)
    : [];

  return (
    <div className="space-y-6">
      <div className="flex flex-col justify-between gap-4 sm:flex-row sm:items-center">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Categories</h1>
          <p className="mt-1 text-sm text-slate-500">
            Organize income and expense streams with custom emoji-tagged categories.
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setEditingCategory(null);
            setModalOpen(true);
          }}
          className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white transition hover:bg-emerald-700"
        >
          <Plus className="h-4 w-4" />
          <span>Add Category</span>
        </button>
      </div>

      <div className="flex gap-2">
        {['ALL', 'INCOME', 'EXPENSE'].map((tab) => (
          <button
            key={tab}
            type="button"
            onClick={() => setActiveFilter(tab)}
            className={`rounded-xl px-4 py-2 text-sm font-semibold transition ${
              activeFilter === tab
                ? 'bg-slate-900 text-white'
                : 'border border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
            }`}
          >
            {tab === 'ALL' ? 'All' : tab === 'INCOME' ? 'Income' : 'Expenses'}
          </button>
        ))}
      </div>

      {loading ? (
        <SkeletonCard rows={5} />
      ) : categories.length === 0 ? (
        <EmptyState
          icon={Tags}
          title="No categories found"
          description="Create custom categories to classify your income and expenses."
        />
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
          {categories.map((cat) => (
            <div
              key={cat.id}
              className="flex items-center justify-between rounded-2xl border border-slate-200 bg-white p-4 shadow-2xs transition hover:shadow-sm"
            >
              <div className="flex min-w-0 items-center gap-3">
                <div className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-slate-100 text-2xl">
                  {cat.icon}
                </div>
                <div className="min-w-0">
                  <h3 className="truncate text-sm font-semibold text-slate-900">{cat.name}</h3>
                  <div className="mt-1 flex items-center gap-2">
                    <span
                      className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${
                        cat.type === 'INCOME'
                          ? 'bg-emerald-50 text-emerald-700'
                          : 'bg-rose-50 text-rose-700'
                      }`}
                    >
                      {cat.type}
                    </span>
                    <span className="text-xs text-slate-400">
                      {cat.transactionCount} item{cat.transactionCount === 1 ? '' : 's'}
                    </span>
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => {
                    setEditingCategory(cat);
                    setModalOpen(true);
                  }}
                  aria-label={`Edit ${cat.name}`}
                  className="rounded-lg p-2 text-slate-400 transition hover:bg-emerald-50 hover:text-emerald-600"
                >
                  <Pencil className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => openDeleteDialog(cat)}
                  aria-label={`Delete ${cat.name}`}
                  className="rounded-lg p-2 text-slate-400 transition hover:bg-rose-50 hover:text-rose-600"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      <CategoryModalForm
        isOpen={modalOpen}
        onClose={() => {
          setModalOpen(false);
          setEditingCategory(null);
        }}
        onSubmit={handleSave}
        initialData={editingCategory}
        submitting={submitting}
      />

      <ConfirmDialog
        isOpen={Boolean(deletingCategory)}
        onClose={() => setDeletingCategory(null)}
        onConfirm={handleDelete}
        title="Delete Category"
        message={
          deletingCategory?.transactionCount > 0
            ? `"${deletingCategory.name}" has ${deletingCategory.transactionCount} linked transaction(s). Select another ${deletingCategory.type.toLowerCase()} category to reassign them before deleting.`
            : `Are you sure you want to delete "${deletingCategory?.name}"?`
        }
        loading={deleting}
        confirmDisabled={
          Boolean(deletingCategory?.transactionCount > 0 && !reassignTargetId)
        }
      >
        {deletingCategory?.transactionCount > 0 && (
          <div>
            <label
              htmlFor="reassign-cat"
              className="mb-1.5 block text-xs font-semibold text-slate-700"
            >
              Reassign linked transactions to:
            </label>
            {sameTypeAlternatives.length === 0 ? (
              <p className="text-xs text-rose-600">
                Create another {deletingCategory.type.toLowerCase()} category first before deleting this one.
              </p>
            ) : (
              <select
                id="reassign-cat"
                value={reassignTargetId}
                onChange={(e) => setReassignTargetId(e.target.value)}
                className="w-full rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm outline-none focus:border-emerald-500"
              >
                {sameTypeAlternatives.map((alt) => (
                  <option key={alt.id} value={alt.id}>
                    {alt.icon} {alt.name}
                  </option>
                ))}
              </select>
            )}
          </div>
        )}
      </ConfirmDialog>
    </div>
  );
}
