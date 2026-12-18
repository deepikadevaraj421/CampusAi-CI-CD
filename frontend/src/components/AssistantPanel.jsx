import React, { useState } from 'react';
import api from '../api/client';

export default function AssistantPanel({ endpoint, title, subtitle, suggestions = [] }) {
  const [messages, setMessages] = useState([]);
  const [input, setInput] = useState('');
  const [loading, setLoading] = useState(false);

  const ask = async (questionText) => {
    const q = (questionText ?? input).trim();
    if (!q || loading) return;
    setInput('');
    setMessages((prev) => [...prev, { role: 'user', text: q }]);
    setLoading(true);
    try {
      const { data } = await api.post(endpoint, { question: q });
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: data.answer || 'No answer available.',
          columns: data.columns || null,
          table: data.table || null,
          intent: data.intent || '',
        },
      ]);
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          role: 'assistant',
          text: err.response?.data?.message || 'Unable to reach AI Assistant.',
        },
      ]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="bg-white rounded-xl border border-slate-200 p-5 shadow-sm">
      <div className="mb-4">
        <h2 className="text-xl font-bold text-slate-900">{title || 'AI Assistant'}</h2>
        {subtitle && <p className="text-sm text-slate-500">{subtitle}</p>}
      </div>

      <div className="space-y-3 max-h-[420px] overflow-y-auto mb-4 pr-1">
        {messages.map((m, idx) => (
          <div
            key={idx}
            className={`p-3 rounded-lg text-sm whitespace-pre-wrap ${
              m.role === 'user'
                ? 'bg-blue-600 text-white ml-auto max-w-[80%]'
                : 'bg-slate-50 text-slate-800 border border-slate-200'
            }`}
          >
            <div>{m.text}</div>
            {m.table && m.table.length > 0 && m.columns && (
              <div className="mt-3 overflow-x-auto">
                <table className="min-w-full text-xs border border-slate-200 bg-white">
                  <thead className="bg-slate-100">
                    <tr>
                      {m.columns.map((c) => (
                        <th key={c} className="px-2 py-1.5 text-left font-semibold border-b">
                          {c}
                        </th>
                      ))}
                    </tr>
                  </thead>
                  <tbody>
                    {m.table.map((row, rIdx) => (
                      <tr key={rIdx} className="border-b last:border-b-0">
                        {m.columns.map((c) => (
                          <td key={c} className="px-2 py-1.5">
                            {row[c] ?? '—'}
                          </td>
                        ))}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        ))}
      </div>

      {suggestions.length > 0 && (
        <div className="flex flex-wrap gap-2 mb-3">
          {suggestions.map((s) => (
            <button
              key={s}
              type="button"
              onClick={() => ask(s)}
              className="text-xs px-3 py-1.5 rounded-full bg-blue-50 text-blue-700 hover:bg-blue-100 border border-blue-200"
            >
              {s}
            </button>
          ))}
        </div>
      )}

      <form
        onSubmit={(e) => {
          e.preventDefault();
          ask();
        }}
        className="flex gap-2"
      >
        <input
          type="text"
          value={input}
          onChange={(e) => setInput(e.target.value)}
          placeholder="Ask about your academics, students, or analytics..."
          className="flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500"
        />
        <button
          type="submit"
          disabled={loading}
          className="px-4 py-2 rounded-lg bg-blue-600 text-white text-sm font-semibold hover:bg-blue-700 disabled:opacity-50"
        >
          {loading ? 'Thinking...' : 'Send'}
        </button>
      </form>
    </div>
  );
}
