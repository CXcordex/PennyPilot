import { TrendingDown } from 'lucide-react';
import TransactionLedgerPage from '../components/income/TransactionLedgerPage';
import { expenseApi } from '../services/endpoints';

export default function ExpensesPage() {
  return (
    <TransactionLedgerPage
      type="EXPENSE"
      typeLabel="Expense"
      pageTitle="Expense Management"
      pageSubtitle="Monitor bills, purchases, and recurring spending across categories."
      api={expenseApi}
      icon={TrendingDown}
      accentColor="#e11d48"
    />
  );
}
