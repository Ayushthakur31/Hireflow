import React from 'react';
import { Cpu, Sparkles } from 'lucide-react';

export const AiProvenanceBadge: React.FC<{
  aiGenerated: boolean;
  provider: string;
}> = ({ aiGenerated, provider }) => {
  if (aiGenerated) {
    return (
      <span className="inline-flex items-center gap-1.5 rounded-full border border-violet-200 bg-violet-50 px-2.5 py-0.5 text-xs font-medium text-violet-700">
        <Sparkles className="h-3.5 w-3.5" />
        AI Generated ({provider})
      </span>
    );
  }
  return (
    <span className="inline-flex items-center gap-1.5 rounded-full border border-slate-200 bg-slate-100 px-2.5 py-0.5 text-xs font-medium text-slate-700">
      <Cpu className="h-3.5 w-3.5" />
      Rule-Based Fallback ({provider})
    </span>
  );
};
