import React, { useEffect, useState } from 'react';
import { Download, FileText, Sparkles, Star, Trash2, Upload } from 'lucide-react';
import { resumesApi } from '../../services/api/resumesApi';
import { aiApi } from '../../services/api/analyticsAdminAiApi';
import { jobsApi } from '../../services/api/jobsApi';
import { candidateApi } from '../../services/api/candidateApi';
import { useToast } from '../../hooks';
import { ConfirmDialog, EmptyState, ErrorState, LoadingState } from '../../components/ui';
import { AiProvenanceBadge } from '../../components/AiProvenanceBadge';
import { extractApiError } from '../../utils/errors';
import { formatDateTime, formatFileSize } from '../../utils/format';
import type { Job, ParsedResume, ResumeItem, ResumeMatchResult } from '../../types';

export const CandidateResumesPage: React.FC = () => {
  const { showToast } = useToast();
  const [resumes, setResumes] = useState<ResumeItem[]>([]);
  const [jobs, setJobs] = useState<Job[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [uploading, setUploading] = useState(false);

  const [deleteId, setDeleteId] = useState<number | null>(null);
  const [parsed, setParsed] = useState<ParsedResume | null>(null);
  const [parsing, setParsing] = useState(false);
  const [selectedJobId, setSelectedJobId] = useState<string>('');
  const [matchResult, setMatchResult] = useState<ResumeMatchResult | null>(null);
  const [matching, setMatching] = useState(false);

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [r, j] = await Promise.all([resumesApi.getMyResumes(), jobsApi.listPublished(0, 20)]);
      setResumes(r);
      setJobs(j.content);
      if (j.content.length > 0 && !selectedJobId) {
        setSelectedJobId(String(j.content[0].id));
      }
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void load();
  }, []);

  const handleUpload = async (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    try {
      await resumesApi.upload(file, true);
      showToast('Resume uploaded and set as primary', 'success');
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setUploading(false);
      e.target.value = '';
    }
  };

  const handleParse = async (resumeId: number) => {
    setParsing(true);
    try {
      const result = await aiApi.parseStoredResume(resumeId);
      setParsed(result);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setParsing(false);
    }
  };

  const handleImportParsedSkills = async () => {
    if (!parsed || parsed.skills.length === 0) return;
    try {
      for (const skill of parsed.skills) {
        await candidateApi.addSkill({ skillName: skill, proficiencyLevel: 'INTERMEDIATE' });
      }
      showToast(`Imported ${parsed.skills.length} reviewed skills to your profile`, 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleRunMatch = async (resumeId?: number) => {
    if (!selectedJobId) return;
    setMatching(true);
    try {
      const res = await aiApi.matchResumeToJob({
        jobId: Number(selectedJobId),
        resumeId: resumeId ?? null,
      });
      setMatchResult(res);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setMatching(false);
    }
  };

  return (
    <div className="space-y-6">
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">Resume Management &amp; AI Insights</h1>
          <p className="text-sm text-slate-500">Upload PDF or DOCX resumes (max 5MB), parse details for review, and evaluate job fit</p>
        </div>
        <label className="btn-primary cursor-pointer">
          <Upload className="h-4 w-4" />
          {uploading ? 'Uploading...' : 'Upload PDF / DOCX'}
          <input
            type="file"
            accept=".pdf,.docx,application/pdf,application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            className="hidden"
            onChange={handleUpload}
            disabled={uploading}
          />
        </label>
      </div>

      {loading && <LoadingState message="Loading your resumes..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && resumes.length === 0 && (
        <EmptyState
          title="No resumes uploaded yet"
          description="Upload a PDF or DOCX resume to attach to job applications and unlock skill-gap analysis."
        />
      )}

      {!loading && !error && resumes.length > 0 && (
        <div className="grid gap-4 md:grid-cols-2">
          {resumes.map((r) => (
            <div key={r.id} className={`card p-5 space-y-4 ${r.active ? 'border-indigo-300 ring-1 ring-indigo-200' : ''}`}>
              <div className="flex items-start justify-between gap-3">
                <div className="flex items-start gap-3 min-w-0">
                  <div className="rounded-lg bg-indigo-50 p-2.5 text-indigo-600">
                    <FileText className="h-5 w-5" />
                  </div>
                  <div className="min-w-0">
                    <p className="truncate font-semibold text-slate-900 text-sm">{r.originalFilename}</p>
                    <p className="text-xs text-slate-500">
                      {formatFileSize(r.fileSizeBytes)} • Uploaded {formatDateTime(r.uploadedAt)}
                    </p>
                  </div>
                </div>
                {r.active && (
                  <span className="inline-flex items-center gap-1 rounded-full bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700">
                    <Star className="h-3 w-3 fill-indigo-600" /> Primary
                  </span>
                )}
              </div>

              <div className="flex flex-wrap gap-2">
                {!r.active && (
                  <button
                    type="button"
                    onClick={() => resumesApi.setPrimary(r.id).then(() => { showToast('Primary resume updated', 'success'); void load(); })}
                    className="btn-secondary text-xs px-3 py-1.5"
                  >
                    Set Primary
                  </button>
                )}
                <button
                  type="button"
                  onClick={() => resumesApi.download(r.id, r.originalFilename)}
                  className="btn-secondary text-xs px-3 py-1.5"
                >
                  <Download className="h-3.5 w-3.5" /> Download
                </button>
                <button
                  type="button"
                  disabled={parsing}
                  onClick={() => handleParse(r.id)}
                  className="btn-secondary text-xs px-3 py-1.5"
                >
                  <Sparkles className="h-3.5 w-3.5" /> {parsing ? 'Parsing...' : 'Parse & Review'}
                </button>
                <button
                  type="button"
                  onClick={() => setDeleteId(r.id)}
                  className="btn-secondary text-xs px-2.5 py-1.5 text-rose-600 hover:bg-rose-50"
                  aria-label="Delete resume"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {parsed && (
        <div className="card p-6 space-y-4 border-indigo-200">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Extracted Resume Preview (Review Before Saving)</h2>
              <p className="text-xs text-slate-500">{parsed.note}</p>
            </div>
            <div className="flex items-center gap-2">
              <AiProvenanceBadge aiGenerated={parsed.aiGenerated} provider={parsed.provider} />
              {parsed.skills.length > 0 && (
                <button type="button" onClick={handleImportParsedSkills} className="btn-primary text-xs px-3 py-1.5">
                  Import Skills to Profile
                </button>
              )}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-3 text-sm">
            <div><span className="text-xs text-slate-500 block">Name</span>{parsed.name || '—'}</div>
            <div><span className="text-xs text-slate-500 block">Email</span>{parsed.email || '—'}</div>
            <div><span className="text-xs text-slate-500 block">Phone</span>{parsed.phone || '—'}</div>
          </div>

          <div>
            <p className="text-xs font-semibold uppercase text-slate-500 mb-1.5">Detected Skills</p>
            <div className="flex flex-wrap gap-1.5">
              {parsed.skills.length > 0 ? parsed.skills.map((s) => (
                <span key={s} className="rounded bg-indigo-50 px-2.5 py-0.5 text-xs font-medium text-indigo-700">{s}</span>
              )) : <span className="text-xs text-slate-500">No skills matched.</span>}
            </div>
          </div>

          <div className="grid gap-4 sm:grid-cols-2 text-xs text-slate-700">
            <div>
              <p className="font-semibold text-slate-500 uppercase mb-1">Education</p>
              <ul className="list-disc pl-4 space-y-1">{parsed.education.map((e, i) => <li key={i}>{e}</li>)}</ul>
            </div>
            <div>
              <p className="font-semibold text-slate-500 uppercase mb-1">Experience</p>
              <ul className="list-disc pl-4 space-y-1">{parsed.experience.map((e, i) => <li key={i}>{e}</li>)}</ul>
            </div>
          </div>
        </div>
      )}

      {jobs.length > 0 && (
        <div className="card p-6 space-y-4">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Resume-Job Match Evaluator</h2>
              <p className="text-xs text-slate-500">Compare your profile &amp; primary resume against published jobs</p>
            </div>
            <div className="flex gap-2">
              <select className="input-field max-w-xs" value={selectedJobId} onChange={(e) => setSelectedJobId(e.target.value)}>
                {jobs.map((j) => (
                  <option key={j.id} value={j.id}>{j.title} — {j.companyName}</option>
                ))}
              </select>
              <button
                type="button"
                disabled={matching}
                onClick={() => handleRunMatch(resumes.find((r) => r.active)?.id)}
                className="btn-primary shrink-0"
              >
                <Sparkles className="h-4 w-4" /> {matching ? 'Scoring...' : 'Evaluate Match'}
              </button>
            </div>
          </div>

          {matchResult && (
            <div className="rounded-lg border border-slate-200 bg-slate-50 p-4 space-y-3">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <p className="text-lg font-bold text-indigo-700">
                  {matchResult.overallMatchScore}% Skill &amp; Experience Alignment
                </p>
                <AiProvenanceBadge aiGenerated={matchResult.aiGenerated} provider={matchResult.provider} />
              </div>
              <p className="text-sm text-slate-700">{matchResult.matchExplanation}</p>
              <div className="grid gap-3 sm:grid-cols-2 text-xs">
                <div>
                  <p className="font-semibold text-emerald-700 mb-1">Matching Skills</p>
                  <div className="flex flex-wrap gap-1">
                    {matchResult.matchingSkills.map((s) => (
                      <span key={s} className="rounded bg-emerald-100 px-2 py-0.5 text-emerald-800">{s}</span>
                    ))}
                  </div>
                </div>
                <div>
                  <p className="font-semibold text-amber-700 mb-1">Missing Skills</p>
                  <div className="flex flex-wrap gap-1">
                    {matchResult.missingSkills.map((s) => (
                      <span key={s} className="rounded bg-amber-100 px-2 py-0.5 text-amber-800">{s}</span>
                    ))}
                  </div>
                </div>
              </div>
              <p className="text-[11px] text-slate-500">{matchResult.disclaimer}</p>
            </div>
          )}
        </div>
      )}

      <ConfirmDialog
        open={deleteId !== null}
        title="Delete Resume"
        description="Are you sure you want to permanently remove this resume? Resumes linked to submitted applications cannot be deleted."
        confirmLabel="Delete"
        danger
        onCancel={() => setDeleteId(null)}
        onConfirm={async () => {
          if (!deleteId) return;
          try {
            await resumesApi.delete(deleteId);
            showToast('Resume deleted', 'info');
            setDeleteId(null);
            await load();
          } catch (err) {
            showToast(extractApiError(err).message, 'error');
            setDeleteId(null);
          }
        }}
      />
    </div>
  );
};
