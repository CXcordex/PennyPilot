import { useState } from 'react';
import EmojiPicker from 'emoji-picker-react';
import { Smile } from 'lucide-react';

export default function EmojiPickerField({ value, onChange }) {
  const [open, setOpen] = useState(false);

  return (
    <div className="relative">
      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        className="flex items-center gap-3 rounded-xl border border-slate-200 bg-slate-50 px-3.5 py-2.5 text-sm font-medium text-slate-700 transition hover:border-emerald-400 hover:bg-white"
      >
        <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-white text-xl shadow-xs">
          {value || <Smile className="h-5 w-5 text-slate-400" />}
        </span>
        <span>{value ? 'Change icon' : 'Select icon'}</span>
      </button>

      {open && (
        <div className="absolute left-0 top-14 z-50 shadow-2xl">
          <EmojiPicker
            onEmojiClick={(emojiData) => {
              onChange(emojiData.emoji);
              setOpen(false);
            }}
            height={360}
            width={300}
            lazyLoadEmojis
          />
        </div>
      )}
    </div>
  );
}
