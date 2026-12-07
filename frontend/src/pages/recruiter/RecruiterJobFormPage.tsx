import React, { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Save, Sparkles } from 'lucide-react';
import { jobsApi } from '../../services/api/jobsApi';
import { aiApi } from '../../services/api/analyticsAdminAiApi';
import { useToast } from '../../hooks';
import { AiProvenanceBadge } from '../../components/AiProvenanceBadge';
import { LoadingState } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import type { EmploymentType, WorkMode } from '../../types';

export const RecruiterJobFormPage: React.FC = () => {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [loading, setLoading] = useState(isEdit);
  const [saving, setSaving] = useState(false);
  const [generating, setGenerating] = useState(false);
  const [aiMeta, setAiMeta] = useState<{ aiGenerated: boolean; provider: string } | null>(null);

  const [form, setForm] = useState({
    title: '',
    description: '',
    responsibilities: '',
    qualifications: '',
    requiredSkillsText: '',
    preferredSkillsText: '',
    minExperienceYears: 1,
    maxExperienceYears: 4,
    employmentType: 'FULL_TIME' as EmploymentType,
    workMode: 'HYBRID' as WorkMode,
    location: '',
    salaryMin: '',
    salaryMax: '',
    salaryCurrency: 'USD',
    openingsCount: 1,
    applicationDeadline: '',
    publishImmediately: true,
  });

  useEffect(() => {
    if (!id) return;
    jobsApi
      .getById(Number(id))
      .then((job) => {
        setForm({
          title: job.title,
          description: job.description,
          responsibilities: job.responsibilities || '',
          qualifications: job.qualifications || '',
          requiredSkillsText: job.requiredSkills.join(', '),
          preferredSkillsText: job.preferredSkills.join(', '),
          minExperienceYears: job.minExperienceYears,
          maxExperienceYears: job.maxExperienceYears ?? job.minExperienceYears,
          employmentType: job.employmentType,
          workMode: job.workMode,
          location: job.location,
          salaryMin: job.salaryMin != null ? String(job.salaryMin) : '',
          salaryMax: job.salaryMax != null ? String(job.salaryMax) : '',
          salaryCurrency: job.salaryCurrency || 'USD',
          openingsCount: job.openingsCount,
          applicationDeadline: job.applicationDeadline || '',
          publishImmediately: job.status === 'OPEN',
        });
      })
      .catch((err) => showToast(extractApiError(err).message, 'error'))
      .finally(() => setLoading(false));
  }, [id]);

  const parseList = (text: string) =>
    text
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean);

  const handleGenerateJd = async () => {
    if (!form.title.trim()) {
      showToast('Enter a job title before generating a description', 'error');
      return;
    }
    setGenerating(true);
    try {
      const generated = await aiApi.generateJobDescription({
        jobTitle: form.title.trim(),
        requiredSkills: parseList(form.requiredSkillsText),
        minExperienceYears: form.minExperienceYears,
        location: form.location.trim() || undefined,
        employmentType: form.employmentType,
      });
      setForm((prev) => ({
        ...prev,
        description: generated.overview,
        responsibilities: generated.responsibilities.map((r) => `• ${r}`).join('\n'),
        qualifications: [
          ...generated.requiredQualifications.map((q) => `• ${q}`),
          ...generated.preferredQualifications.map((p) => `• Preferred: ${p}`),
        ].join('\n'),
      }));
      setAiMeta({ aiGenerated: generated.aiGenerated, provider: generated.provider });
      showToast('Draft generated — review and edit before saving', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setGenerating(false);
    }
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setSaving(true);
    try {
      const payload = {
        title: form.title.trim(),
        description: form.description.trim(),
        responsibilities: form.responsibilities.trim() || undefined,
        qualifications: form.qualifications.trim() || undefined,
        requiredSkills: parseList(form.requiredSkillsText),
        preferredSkills: parseList(form.preferredSkillsText),
        minExperienceYears: Number(form.minExperienceYears),
        maxExperienceYears: form.maxExperienceYears !== undefined ? Number(form.maxExperienceYears) : null,
        employmentType: form.employmentType,
        workMode: form.workMode,
        location: form.location.trim(),
        salaryMin: form.salaryMin ? Number(form.salaryMin) : null,
        salaryMax: form.salaryMax ? Number(form.salaryMax) : null,
        salaryCurrency: form.salaryCurrency || 'USD',
        openingsCount: Number(form.openingsCount) || 1,
        applicationDeadline: form.applicationDeadline || null,
        publishImmediately: form.publishImmediately,
      };
      if (isEdit) {
        await jobsApi.update(Number(id), payload);
        showToast('Job updated', 'success');
      } else {
        await jobsApi.create(payload);
        showToast(form.publishImmediately ? 'Job created and published' : 'Job saved as draft', 'success');
      }
      navigate('/recruiter/jobs');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSaving(false);
    }
  };

  if (loading) return <LoadingState message="Loading job..." />;

  return (
    <div className="max-w-4xl space-y-6">
      <Link to="/recruiter/jobs" className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-600 hover:text-slate-900">
        <ArrowLeft className="h-4 w-4" /> Back to Jobs
      </Link>

      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-slate-900">{isEdit ? 'Edit Job Posting' : 'Create Job Posting'}</h1>
          <p className="text-sm text-slate-500">Define skills and requirements or generate an editable draft with AI</p>
        </div>
        <div className="flex items-center gap-2">
          {aiMeta && <AiProvenanceBadge aiGenerated={aiMeta.aiGenerated} provider={aiMeta.provider} />}
          <button type="button" onClick={handleGenerateJd} disabled={generating} className="btn-secondary">
            <Sparkles className="h-4 w-4 text-indigo-600" />
            {generating ? 'Generating...' : 'Generate JD Draft'}
          </button>
        </div>
      </div>

      <form onSubmit={handleSubmit} className="card p-6 space-y-4">
        <div className="grid gap-4 sm:grid-cols-2">
          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-slate-600 mb-1">Job Title</label>
            <input className="input-field" required placeholder="e.g. SDE-1 Java Backend Engineer" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Location</label>
            <input className="input-field" required placeholder="Bengaluru / Remote" value={form.location} onChange={(e) => setForm({ ...form, location: e.target.value })} />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Employment Type</label>
              <select className="input-field" value={form.employmentType} onChange={(e) => setForm({ ...form, employmentType: e.target.value as EmploymentType })}>
                <option value="FULL_TIME">Full Time</option>
                <option value="PART_TIME">Part Time</option>
                <option value="CONTRACT">Contract</option>
                <option value="INTERNSHIP">Internship</option>
              </select>
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Work Mode</label>
              <select className="input-field" value={form.workMode} onChange={(e) => setForm({ ...form, workMode: e.target.value as WorkMode })}>
                <option value="ONSITE">Onsite</option>
                <option value="HYBRID">Hybrid</option>
                <option value="REMOTE">Remote</option>
              </select>
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Required Skills (comma-separated)</label>
            <input className="input-field" placeholder="Java, Spring Boot, PostgreSQL" value={form.requiredSkillsText} onChange={(e) => setForm({ ...form, requiredSkillsText: e.target.value })} />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Preferred Skills (comma-separated)</label>
            <input className="input-field" placeholder="Docker, Kafka, Redis" value={form.preferredSkillsText} onChange={(e) => setForm({ ...form, preferredSkillsText: e.target.value })} />
          </div>

          <div className="grid grid-cols-2 gap-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Min Exp (Years)</label>
              <input type="number" min={0} max={50} className="input-field" value={form.minExperienceYears} onChange={(e) => setForm({ ...form, minExperienceYears: Number(e.target.value) })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Max Exp (Years)</label>
              <input type="number" min={0} max={50} className="input-field" value={form.maxExperienceYears} onChange={(e) => setForm({ ...form, maxExperienceYears: Number(e.target.value) })} />
            </div>
          </div>

          <div className="grid grid-cols-3 gap-2">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Min Salary</label>
              <input type="number" min={0} className="input-field" value={form.salaryMin} onChange={(e) => setForm({ ...form, salaryMin: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Max Salary</label>
              <input type="number" min={0} className="input-field" value={form.salaryMax} onChange={(e) => setForm({ ...form, salaryMax: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Currency</label>
              <input className="input-field" maxLength={10} value={form.salaryCurrency} onChange={(e) => setForm({ ...form, salaryCurrency: e.target.value })} />
            </div>
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Openings</label>
            <input type="number" min={1} max={1000} className="input-field" value={form.openingsCount} onChange={(e) => setForm({ ...form, openingsCount: Number(e.target.value) })} />
          </div>

          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Application Deadline</label>
            <input type="date" className="input-field" value={form.applicationDeadline} onChange={(e) => setForm({ ...form, applicationDeadline: e.target.value })} />
          </div>

          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-slate-600 mb-1">Job Description / Overview</label>
            <textarea rows={4} required className="input-field" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </div>

          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-slate-600 mb-1">Responsibilities</label>
            <textarea rows={4} className="input-field" value={form.responsibilities} onChange={(e) => setForm({ ...form, responsibilities: e.target.value })} />
          </div>

          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-slate-600 mb-1">Qualifications</label>
            <textarea rows={3} className="input-field" value={form.qualifications} onChange={(e) => setForm({ ...form, qualifications: e.target.value })} />
          </div>
        </div>

        {!isEdit && (
          <label className="inline-flex items-center gap-2 text-sm text-slate-700">
            <input type="checkbox" checked={form.publishImmediately} onChange={(e) => setForm({ ...form, publishImmediately: e.target.checked })} />
            Publish immediately (visible to candidates)
          </label>
        )}

        <div className="pt-2 flex justify-end gap-2">
          <Link to="/recruiter/jobs" className="btn-secondary">Cancel</Link>
          <button type="submit" disabled={saving} className="btn-primary">
            <Save className="h-4 w-4" /> {saving ? 'Saving...' : isEdit ? 'Save Changes' : 'Create Job'}
          </button>
        </div>
      </form>
    </div>
  );
};
