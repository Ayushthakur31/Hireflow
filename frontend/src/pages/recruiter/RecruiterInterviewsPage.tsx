import React, { useCallback, useEffect, useState } from 'react';
import { Calendar, CheckCircle2, MessageSquare, Sparkles, XCircle } from 'lucide-react';
import { interviewsApi } from '../../services/api/interviewsApi';
import { aiApi } from '../../services/api/analyticsAdminAiApi';
import { useToast } from '../../hooks';
import {
  ConfirmDialog,
  EmptyState,
  ErrorState,
  LoadingState,
  Pagination,
  StatusBadge,
} from '../../components/ui';
import { AiProvenanceBadge } from '../../components/AiProvenanceBadge';
import { extractApiError } from '../../utils/errors';
import { formatDateTime, formatEnumLabel } from '../../utils/format';
import type {
  GeneratedInterviewQuestions,
  InterviewFeedbackItem,
  InterviewItem,
  PagedResponse,
  Recommendation,
} from '../../types';

export const RecruiterInterviewsPage: React.FC = () => {
  const { showToast } = useToast();
  const [data, setData] = useState<PagedResponse<InterviewItem> | null>(null);
  const [page, setPage] = useState(0);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [rescheduleTarget, setRescheduleTarget] = useState<InterviewItem | null>(null);
  const [newTime, setNewTime] = useState('');
  const [cancelTarget, setCancelTarget] = useState<InterviewItem | null>(null);
  const [feedbackTarget, setFeedbackTarget] = useState<InterviewItem | null>(null);
  const [existingFeedback, setExistingFeedback] = useState<InterviewFeedbackItem[]>([]);
  const [feedbackForm, setFeedbackForm] = useState({
    technicalScore: 4,
    communicationScore: 4,
    problemSolvingScore: 4,
    overallRating: 4,
    recommendation: 'HIRE' as Recommendation,
    comments: '',
  });
  const [questions, setQuestions] = useState<GeneratedInterviewQuestions | null>(null);
  const [generatingQ, setGeneratingQ] = useState(false);

  const load = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const res = await interviewsApi.getMyInterviews(page, 10);
      setData(res);
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  }, [page]);

  useEffect(() => {
    void load();
  }, [load]);

  const openFeedback = async (interview: InterviewItem) => {
    setFeedbackTarget(interview);
    try {
      const list = await interviewsApi.getFeedback(interview.id);
      setExistingFeedback(list);
    } catch {
      setExistingFeedback([]);
    }
  };

  const handleGenerateQuestions = async (interview: InterviewItem) => {
    setGeneratingQ(true);
    try {
      const res = await aiApi.generateInterviewQuestions({
        jobId: interview.jobId,
        candidateId: interview.candidateId,
      });
      setQuestions(res);
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setGeneratingQ(false);
    }
  };

  const handleComplete = async (interview: InterviewItem) => {
    try {
      await interviewsApi.update(interview.id, { status: 'COMPLETED' });
      showToast('Interview marked as completed', 'success');
      void load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Interview Management</h1>
        <p className="text-sm text-slate-500">Reschedule rounds, generate AI interview guides, and submit feedback</p>
      </div>

      {loading && <LoadingState message="Loading interviews..." />}
      {!loading && error && <ErrorState message={error} onRetry={load} />}
      {!loading && !error && data && data.content.length === 0 && (
        <EmptyState
          title="No interviews scheduled yet"
          description="Schedule interviews from any job's Applicants page."
        />
      )}

      {!loading && !error && data && data.content.length > 0 && (
        <div className="card overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-sm text-left">
              <thead className="bg-slate-50 border-b border-slate-200 text-xs uppercase text-slate-500">
                <tr>
                  <th className="px-5 py-3">Candidate &amp; Role</th>
                  <th className="px-5 py-3">Round</th>
                  <th className="px-5 py-3">Scheduled Time</th>
                  <th className="px-5 py-3">Status</th>
                  <th className="px-5 py-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.content.map((item) => (
                  <tr key={item.id}>
                    <td className="px-5 py-3.5">
                      <p className="font-medium text-slate-900">{item.candidateName}</p>
                      <p className="text-xs text-slate-500">{item.jobTitle}</p>
                    </td>
                    <td className="px-5 py-3.5 text-slate-600">
                      {item.title} • {formatEnumLabel(item.interviewType)}
                    </td>
                    <td className="px-5 py-3.5 text-slate-500">{formatDateTime(item.scheduledAt)}</td>
                    <td className="px-5 py-3.5"><StatusBadge value={item.status} /></td>
                    <td className="px-5 py-3.5 text-right space-x-1.5 whitespace-nowrap">
                      <button
                        type="button"
                        disabled={generatingQ}
                        onClick={() => handleGenerateQuestions(item)}
                        className="btn-secondary text-xs px-2.5 py-1.5"
                      >
                        <Sparkles className="h-3.5 w-3.5 text-indigo-600" /> AI Questions
                      </button>
                      {item.status !== 'CANCELLED' && (
                        <button
                          type="button"
                          onClick={() => openFeedback(item)}
                          className="btn-secondary text-xs px-2.5 py-1.5"
                        >
                          <MessageSquare className="h-3.5 w-3.5" /> Feedback
                        </button>
                      )}
                      {(item.status === 'SCHEDULED' || item.status === 'RESCHEDULED') && (
                        <>
                          <button
                            type="button"
                            onClick={() => {
                              setRescheduleTarget(item);
                              setNewTime('');
                            }}
                            className="btn-secondary text-xs px-2.5 py-1.5"
                          >
                            <Calendar className="h-3.5 w-3.5" /> Reschedule
                          </button>
                          <button
                            type="button"
                            onClick={() => handleComplete(item)}
                            className="btn-secondary text-xs px-2.5 py-1.5 text-emerald-700"
                          >
                            <CheckCircle2 className="h-3.5 w-3.5" /> Complete
                          </button>
                          <button
                            type="button"
                            onClick={() => setCancelTarget(item)}
                            className="btn-secondary text-xs px-2.5 py-1.5 text-rose-600"
                          >
                            <XCircle className="h-3.5 w-3.5" /> Cancel
                          </button>
                        </>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="px-5 pb-4">
            <Pagination page={data.page} totalPages={data.totalPages} onPageChange={setPage} />
          </div>
        </div>
      )}

      {questions && (
        <div className="card p-6 space-y-4 border-indigo-200">
          <div className="flex flex-wrap items-center justify-between gap-2">
            <div>
              <h2 className="text-base font-semibold text-slate-900">
                Interview Question Guide — {questions.jobTitle}
              </h2>
              {questions.fallbackReason && (
                <p className="text-xs text-slate-500">{questions.fallbackReason}</p>
              )}
            </div>
            <div className="flex items-center gap-2">
              <AiProvenanceBadge aiGenerated={questions.aiGenerated} provider={questions.provider} />
              <button type="button" onClick={() => setQuestions(null)} className="btn-secondary text-xs">
                Close
              </button>
            </div>
          </div>
          <div className="grid gap-4 md:grid-cols-2 text-xs text-slate-700">
            <div>
              <p className="font-semibold uppercase text-slate-500 mb-1">Technical</p>
              <ul className="list-disc pl-4 space-y-1">{questions.technicalQuestions.map((q, i) => <li key={i}>{q}</li>)}</ul>
            </div>
            <div>
              <p className="font-semibold uppercase text-slate-500 mb-1">Problem Solving</p>
              <ul className="list-disc pl-4 space-y-1">{questions.problemSolvingQuestions.map((q, i) => <li key={i}>{q}</li>)}</ul>
            </div>
            <div>
              <p className="font-semibold uppercase text-slate-500 mb-1">Behavioral</p>
              <ul className="list-disc pl-4 space-y-1">{questions.behavioralQuestions.map((q, i) => <li key={i}>{q}</li>)}</ul>
            </div>
            <div>
              <p className="font-semibold uppercase text-slate-500 mb-1">Situational</p>
              <ul className="list-disc pl-4 space-y-1">{questions.situationalQuestions.map((q, i) => <li key={i}>{q}</li>)}</ul>
            </div>
          </div>
        </div>
      )}

      {rescheduleTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              try {
                await interviewsApi.update(rescheduleTarget.id, {
                  scheduledAt: new Date(newTime).toISOString(),
                });
                showToast('Interview rescheduled', 'success');
                setRescheduleTarget(null);
                await load();
              } catch (err) {
                showToast(extractApiError(err).message, 'error');
              }
            }}
            className="card w-full max-w-sm p-6 space-y-4"
          >
            <h2 className="text-base font-semibold text-slate-900">Reschedule Interview</h2>
            <input
              type="datetime-local"
              required
              className="input-field"
              value={newTime}
              onChange={(e) => setNewTime(e.target.value)}
            />
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setRescheduleTarget(null)} className="btn-secondary">Cancel</button>
              <button type="submit" className="btn-primary">Confirm</button>
            </div>
          </form>
        </div>
      )}

      {feedbackTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4">
          <form
            onSubmit={async (e) => {
              e.preventDefault();
              try {
                await interviewsApi.submitFeedback(feedbackTarget.id, feedbackForm);
                showToast('Feedback saved', 'success');
                setFeedbackTarget(null);
              } catch (err) {
                showToast(extractApiError(err).message, 'error');
              }
            }}
            className="card w-full max-w-lg p-6 space-y-4 max-h-[90vh] overflow-y-auto"
          >
            <h2 className="text-base font-semibold text-slate-900">
              Interview Evaluation — {feedbackTarget.candidateName}
            </h2>
            <div className="grid grid-cols-2 gap-3 text-xs">
              <div>
                <label className="block text-slate-600 mb-1">Technical (1-5)</label>
                <input type="number" min={1} max={5} className="input-field" value={feedbackForm.technicalScore} onChange={(e) => setFeedbackForm({ ...feedbackForm, technicalScore: Number(e.target.value) })} />
              </div>
              <div>
                <label className="block text-slate-600 mb-1">Communication (1-5)</label>
                <input type="number" min={1} max={5} className="input-field" value={feedbackForm.communicationScore} onChange={(e) => setFeedbackForm({ ...feedbackForm, communicationScore: Number(e.target.value) })} />
              </div>
              <div>
                <label className="block text-slate-600 mb-1">Problem Solving (1-5)</label>
                <input type="number" min={1} max={5} className="input-field" value={feedbackForm.problemSolvingScore} onChange={(e) => setFeedbackForm({ ...feedbackForm, problemSolvingScore: Number(e.target.value) })} />
              </div>
              <div>
                <label className="block text-slate-600 mb-1">Overall (1-5)</label>
                <input type="number" min={1} max={5} className="input-field" value={feedbackForm.overallRating} onChange={(e) => setFeedbackForm({ ...feedbackForm, overallRating: Number(e.target.value) })} />
              </div>
            </div>
            <div>
              <label className="block text-xs text-slate-600 mb-1">Recommendation</label>
              <select className="input-field" value={feedbackForm.recommendation} onChange={(e) => setFeedbackForm({ ...feedbackForm, recommendation: e.target.value as Recommendation })}>
                <option value="STRONG_HIRE">Strong Hire</option>
                <option value="HIRE">Hire</option>
                <option value="HOLD">Hold</option>
                <option value="NO_HIRE">No Hire</option>
              </select>
            </div>
            <textarea rows={3} className="input-field" placeholder="Structured notes..." value={feedbackForm.comments} onChange={(e) => setFeedbackForm({ ...feedbackForm, comments: e.target.value })} />
            {existingFeedback.length > 0 && (
              <div className="border-t border-slate-200 pt-3 space-y-2">
                <p className="text-xs font-semibold text-slate-500">Submitted Feedback</p>
                {existingFeedback.map((fb) => (
                  <div key={fb.id} className="rounded bg-slate-50 p-2 text-xs">
                    <span className="font-medium">{fb.submittedByName}:</span> {fb.recommendation} ({fb.overallRating}/5) — {fb.comments}
                  </div>
                ))}
              </div>
            )}
            <div className="flex justify-end gap-2">
              <button type="button" onClick={() => setFeedbackTarget(null)} className="btn-secondary">Close</button>
              <button type="submit" className="btn-primary">Submit Feedback</button>
            </div>
          </form>
        </div>
      )}

      <ConfirmDialog
        open={cancelTarget !== null}
        title="Cancel Interview"
        description={`Cancel "${cancelTarget?.title}" with ${cancelTarget?.candidateName}?`}
        confirmLabel="Cancel Interview"
        danger
        onCancel={() => setCancelTarget(null)}
        onConfirm={async () => {
          if (!cancelTarget) return;
          try {
            await interviewsApi.cancel(cancelTarget.id, 'Cancelled by recruiter');
            showToast('Interview cancelled', 'info');
            setCancelTarget(null);
            await load();
          } catch (err) {
            showToast(extractApiError(err).message, 'error');
          }
        }}
      />
    </div>
  );
};
