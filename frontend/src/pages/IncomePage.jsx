import { TrendingUp } from 'lucide-react';
import TransactionLedgerPage from '../components/income/TransactionLedgerPage';
import { incomeApi } from '../services/endpoints';

export default function IncomePage() {
  return (
    <TransactionLedgerPage
      type="INCOME"
      typeLabel="Income"
      pageTitle="Income Management"
      pageSubtitle="Record salary, freelance earnings, investments, and export income statements."
      api={incomeApi}
      icon={TrendingUp}
      accentColor="#059669"
    />
  );
}
