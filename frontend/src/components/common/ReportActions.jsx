import { useState } from 'react';
import { Download, Mail } from 'lucide-react';
import toast from 'react-hot-toast';
import { reportApi } from '../../services/endpoints';
import { extractErrorMessage } from '../../utils/formatters';

export default function ReportActions({ reportType, filterParams = {}, compact = false }) {
  const [downloading, setDownloading] = useState(false);
  const [emailing, setEmailing] = useState(false);

  const cleanParams = Object.fromEntries(
    Object.entries(filterParams).filter(([, v]) => v !== '' && v !== null && v !== undefined)
  );

  const handleDownload = async () => {
    setDownloading(true);
    try {
      const response = await reportApi.download(reportType, cleanParams);
      const disposition = response.headers['content-disposition'] || '';
      const match = disposition.match(/filename="?([^"]+)"?/i);
      const filename = match?.[1] || `pennypilot-${reportType}-report.xlsx`;

      const url = window.URL.createObjectURL(new Blob([response.data]));
      const link = document.createElement('a');
      link.href = url;
      link.setAttribute('download', filename);
      document.body.appendChild(link);
      link.click();
      link.remove();
      window.URL.revokeObjectURL(url);
      toast.success('Excel report downloaded');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Failed to download report'));
    } finally {
      setDownloading(false);
    }
  };

  const handleEmail = async () => {
    setEmailing(true);
    try {
      const res = await reportApi.email(reportType, cleanParams);
      toast.success(res.message || 'Report emailed successfully');
    } catch (err) {
      toast.error(extractErrorMessage(err, 'Unable to send email report'));
    } finally {
      setEmailing(false);
    }
  };

  return (
    <div className="flex flex-wrap items-center gap-2">
      <button
        type="button"
        onClick={handleDownload}
        disabled={downloading}
        className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 shadow-2xs transition hover:border-emerald-300 hover:bg-emerald-50/40 hover:text-emerald-700 disabled:opacity-50"
      >
        <Download className="h-4 w-4" />
        <span>{downloading ? 'Exporting...' : compact ? 'Excel' : 'Download Excel'}</span>
      </button>
      <button
        type="button"
        onClick={handleEmail}
        disabled={emailing}
        className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 shadow-2xs transition hover:border-emerald-300 hover:bg-emerald-50/40 hover:text-emerald-700 disabled:opacity-50"
      >
        <Mail className="h-4 w-4" />
        <span>{emailing ? 'Sending...' : compact ? 'Email' : 'Email Report'}</span>
      </button>
    </div>
  );
}
