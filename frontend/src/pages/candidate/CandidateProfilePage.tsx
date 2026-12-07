import React, { useEffect, useState } from 'react';
import { Plus, Save, Trash2 } from 'lucide-react';
import { candidateApi } from '../../services/api/candidateApi';
import { useToast } from '../../hooks';
import { ErrorState, LoadingState } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import { formatDate, formatEnumLabel } from '../../utils/format';
import type { CandidateProfile, SkillProficiency } from '../../types';

export const CandidateProfilePage: React.FC = () => {
  const { showToast } = useToast();
  const [profile, setProfile] = useState<CandidateProfile | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [savingCore, setSavingCore] = useState(false);

  // Core profile form state
  const [core, setCore] = useState({
    fullName: '',
    phone: '',
    location: '',
    headline: '',
    summary: '',
    totalExperienceYears: 0,
    linkedinUrl: '',
    githubUrl: '',
    portfolioUrl: '',
  });

  // Sub-item inputs
  const [skillName, setSkillName] = useState('');
  const [skillLevel, setSkillLevel] = useState<SkillProficiency>('INTERMEDIATE');
  const [skillYears, setSkillYears] = useState<string>('1');

  const [edu, setEdu] = useState({
    institution: '',
    degree: '',
    fieldOfStudy: '',
    startYear: '2020',
    endYear: '2024',
    grade: '',
  });

  const [exp, setExp] = useState({
    companyName: '',
    jobTitle: '',
    location: '',
    startDate: '',
    endDate: '',
    current: false,
    description: '',
  });

  const [proj, setProj] = useState({
    title: '',
    techStack: '',
    projectUrl: '',
    description: '',
  });

  const [cert, setCert] = useState({
    name: '',
    issuingOrganization: '',
    issueDate: '',
    credentialId: '',
    credentialUrl: '',
  });

  const loadProfile = async () => {
    setLoading(true);
    setError(null);
    try {
      const p = await candidateApi.getMe();
      setProfile(p);
      setCore({
        fullName: p.fullName || '',
        phone: p.phone || '',
        location: p.location || '',
        headline: p.headline || '',
        summary: p.summary || '',
        totalExperienceYears: p.totalExperienceYears ?? 0,
        linkedinUrl: p.linkedinUrl || '',
        githubUrl: p.githubUrl || '',
        portfolioUrl: p.portfolioUrl || '',
      });
    } catch (err) {
      setError(extractApiError(err).message);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadProfile();
  }, []);

  const handleSaveCore = async (e: React.FormEvent) => {
    e.preventDefault();
    setSavingCore(true);
    try {
      const updated = await candidateApi.updateMe(core);
      setProfile(updated);
      showToast('Profile saved', 'success');
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    } finally {
      setSavingCore(false);
    }
  };

  const handleAddSkill = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!skillName.trim()) return;
    try {
      await candidateApi.addSkill({
        skillName: skillName.trim(),
        proficiencyLevel: skillLevel,
        yearsOfExperience: skillYears ? Number(skillYears) : undefined,
      });
      setSkillName('');
      showToast('Skill added', 'success');
      await loadProfile();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleAddEdu = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await candidateApi.addEducation({
        institution: edu.institution,
        degree: edu.degree,
        fieldOfStudy: edu.fieldOfStudy || undefined,
        startYear: edu.startYear ? Number(edu.startYear) : undefined,
        endYear: edu.endYear ? Number(edu.endYear) : undefined,
        grade: edu.grade || undefined,
      });
      setEdu({ institution: '', degree: '', fieldOfStudy: '', startYear: '2020', endYear: '2024', grade: '' });
      showToast('Education added', 'success');
      await loadProfile();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleAddExp = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await candidateApi.addExperience({
        companyName: exp.companyName,
        jobTitle: exp.jobTitle,
        location: exp.location || undefined,
        startDate: exp.startDate,
        endDate: exp.current || !exp.endDate ? undefined : exp.endDate,
        current: exp.current,
        description: exp.description || undefined,
      });
      setExp({ companyName: '', jobTitle: '', location: '', startDate: '', endDate: '', current: false, description: '' });
      showToast('Experience added', 'success');
      await loadProfile();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleAddProj = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await candidateApi.addProject({
        title: proj.title,
        techStack: proj.techStack || undefined,
        projectUrl: proj.projectUrl || undefined,
        description: proj.description || undefined,
      });
      setProj({ title: '', techStack: '', projectUrl: '', description: '' });
      showToast('Project added', 'success');
      await loadProfile();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleAddCert = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await candidateApi.addCertification({
        name: cert.name,
        issuingOrganization: cert.issuingOrganization,
        issueDate: cert.issueDate || undefined,
        credentialId: cert.credentialId || undefined,
        credentialUrl: cert.credentialUrl || undefined,
      });
      setCert({ name: '', issuingOrganization: '', issueDate: '', credentialId: '', credentialUrl: '' });
      showToast('Certification added', 'success');
      await loadProfile();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  if (loading) return <LoadingState message="Loading candidate profile..." />;
  if (error || !profile) return <ErrorState message={error || 'Unable to load profile'} onRetry={loadProfile} />;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Candidate Profile</h1>
        <p className="text-sm text-slate-500">Keep your skills, experience, projects, and links up to date</p>
      </div>

      <form onSubmit={handleSaveCore} className="card p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-semibold text-slate-900">Basic Information &amp; Links</h2>
          <button type="submit" disabled={savingCore} className="btn-primary">
            <Save className="h-4 w-4" /> {savingCore ? 'Saving...' : 'Save Profile'}
          </button>
        </div>

        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-3">
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Full Name</label>
            <input className="input-field" required value={core.fullName} onChange={(e) => setCore({ ...core, fullName: e.target.value })} />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Phone</label>
            <input className="input-field" value={core.phone} onChange={(e) => setCore({ ...core, phone: e.target.value })} />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Location</label>
            <input className="input-field" value={core.location} onChange={(e) => setCore({ ...core, location: e.target.value })} />
          </div>
          <div className="sm:col-span-2">
            <label className="block text-xs font-medium text-slate-600 mb-1">Headline</label>
            <input className="input-field" placeholder="e.g. Java & Spring Boot Backend Engineer" value={core.headline} onChange={(e) => setCore({ ...core, headline: e.target.value })} />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Total Experience (Years)</label>
            <input type="number" min={0} max={60} className="input-field" value={core.totalExperienceYears} onChange={(e) => setCore({ ...core, totalExperienceYears: Number(e.target.value) })} />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">LinkedIn URL</label>
            <input className="input-field" placeholder="https://linkedin.com/in/..." value={core.linkedinUrl} onChange={(e) => setCore({ ...core, linkedinUrl: e.target.value })} />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">GitHub URL</label>
            <input className="input-field" placeholder="https://github.com/..." value={core.githubUrl} onChange={(e) => setCore({ ...core, githubUrl: e.target.value })} />
          </div>
          <div>
            <label className="block text-xs font-medium text-slate-600 mb-1">Portfolio URL</label>
            <input className="input-field" placeholder="https://..." value={core.portfolioUrl} onChange={(e) => setCore({ ...core, portfolioUrl: e.target.value })} />
          </div>
          <div className="sm:col-span-2 lg:col-span-3">
            <label className="block text-xs font-medium text-slate-600 mb-1">Summary</label>
            <textarea rows={3} className="input-field" value={core.summary} onChange={(e) => setCore({ ...core, summary: e.target.value })} />
          </div>
        </div>
      </form>

      {/* Skills */}
      <div className="card p-6 space-y-4">
        <h2 className="text-base font-semibold text-slate-900">Skills</h2>
        <form onSubmit={handleAddSkill} className="grid gap-3 sm:grid-cols-4">
          <input className="input-field sm:col-span-2" placeholder="Skill name (e.g. Spring Boot)" value={skillName} onChange={(e) => setSkillName(e.target.value)} required />
          <select className="input-field" value={skillLevel} onChange={(e) => setSkillLevel(e.target.value as SkillProficiency)}>
            <option value="BEGINNER">Beginner</option>
            <option value="INTERMEDIATE">Intermediate</option>
            <option value="ADVANCED">Advanced</option>
            <option value="EXPERT">Expert</option>
          </select>
          <div className="flex gap-2">
            <input type="number" min={0} max={50} className="input-field w-20" placeholder="Yrs" value={skillYears} onChange={(e) => setSkillYears(e.target.value)} />
            <button type="submit" className="btn-primary flex-1">
              <Plus className="h-4 w-4" /> Add
            </button>
          </div>
        </form>
        <div className="flex flex-wrap gap-2">
          {profile.skills.map((s) => (
            <span key={s.id} className="inline-flex items-center gap-2 rounded-full border border-indigo-200 bg-indigo-50 px-3 py-1 text-xs font-medium text-indigo-800">
              {s.skillName} • {formatEnumLabel(s.proficiencyLevel)}
              <button
                type="button"
                onClick={() => candidateApi.removeSkill(s.id).then(loadProfile)}
                className="text-indigo-500 hover:text-rose-600"
                aria-label={`Remove ${s.skillName}`}
              >
                ×
              </button>
            </span>
          ))}
        </div>
      </div>

      {/* Education & Experience */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Education</h2>
          <form onSubmit={handleAddEdu} className="space-y-3">
            <div className="grid gap-3 sm:grid-cols-2">
              <input className="input-field" placeholder="Institution" required value={edu.institution} onChange={(e) => setEdu({ ...edu, institution: e.target.value })} />
              <input className="input-field" placeholder="Degree (e.g. B.Tech)" required value={edu.degree} onChange={(e) => setEdu({ ...edu, degree: e.target.value })} />
              <input className="input-field" placeholder="Field of Study" value={edu.fieldOfStudy} onChange={(e) => setEdu({ ...edu, fieldOfStudy: e.target.value })} />
              <input className="input-field" placeholder="Grade / GPA" value={edu.grade} onChange={(e) => setEdu({ ...edu, grade: e.target.value })} />
              <input type="number" className="input-field" placeholder="Start Year" value={edu.startYear} onChange={(e) => setEdu({ ...edu, startYear: e.target.value })} />
              <input type="number" className="input-field" placeholder="End Year" value={edu.endYear} onChange={(e) => setEdu({ ...edu, endYear: e.target.value })} />
            </div>
            <button type="submit" className="btn-secondary">
              <Plus className="h-4 w-4" /> Add Education
            </button>
          </form>
          <div className="space-y-2">
            {profile.education.map((item) => (
              <div key={item.id} className="flex items-start justify-between rounded-lg border border-slate-200 p-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{item.degree} {item.fieldOfStudy ? `in ${item.fieldOfStudy}` : ''}</p>
                  <p className="text-xs text-slate-600">{item.institution} ({item.startYear}–{item.endYear || 'Present'})</p>
                </div>
                <button type="button" onClick={() => candidateApi.deleteEducation(item.id).then(loadProfile)} className="text-slate-400 hover:text-rose-600">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        </div>

        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Work Experience</h2>
          <form onSubmit={handleAddExp} className="space-y-3">
            <div className="grid gap-3 sm:grid-cols-2">
              <input className="input-field" placeholder="Company" required value={exp.companyName} onChange={(e) => setExp({ ...exp, companyName: e.target.value })} />
              <input className="input-field" placeholder="Job Title" required value={exp.jobTitle} onChange={(e) => setExp({ ...exp, jobTitle: e.target.value })} />
              <div>
                <label className="block text-[11px] text-slate-500 mb-0.5">Start Date</label>
                <input type="date" required className="input-field" value={exp.startDate} onChange={(e) => setExp({ ...exp, startDate: e.target.value })} />
              </div>
              <div>
                <label className="block text-[11px] text-slate-500 mb-0.5">End Date</label>
                <input type="date" disabled={exp.current} className="input-field" value={exp.endDate} onChange={(e) => setExp({ ...exp, endDate: e.target.value })} />
              </div>
            </div>
            <label className="inline-flex items-center gap-2 text-xs text-slate-600">
              <input type="checkbox" checked={exp.current} onChange={(e) => setExp({ ...exp, current: e.target.checked })} />
              Currently working here
            </label>
            <textarea rows={2} className="input-field" placeholder="Responsibilities & impact..." value={exp.description} onChange={(e) => setExp({ ...exp, description: e.target.value })} />
            <button type="submit" className="btn-secondary">
              <Plus className="h-4 w-4" /> Add Experience
            </button>
          </form>
          <div className="space-y-2">
            {profile.experience.map((item) => (
              <div key={item.id} className="flex items-start justify-between rounded-lg border border-slate-200 p-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{item.jobTitle}</p>
                  <p className="text-xs text-slate-600">
                    {item.companyName} • {formatDate(item.startDate)} – {item.current ? 'Present' : formatDate(item.endDate)}
                  </p>
                </div>
                <button type="button" onClick={() => candidateApi.deleteExperience(item.id).then(loadProfile)} className="text-slate-400 hover:text-rose-600">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Projects & Certifications */}
      <div className="grid gap-6 lg:grid-cols-2">
        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Projects</h2>
          <form onSubmit={handleAddProj} className="space-y-3">
            <input className="input-field" placeholder="Project Title" required value={proj.title} onChange={(e) => setProj({ ...proj, title: e.target.value })} />
            <input className="input-field" placeholder="Tech Stack (e.g. Java, Spring Boot, React)" value={proj.techStack} onChange={(e) => setProj({ ...proj, techStack: e.target.value })} />
            <input className="input-field" placeholder="Project / GitHub URL" value={proj.projectUrl} onChange={(e) => setProj({ ...proj, projectUrl: e.target.value })} />
            <textarea rows={2} className="input-field" placeholder="Description" value={proj.description} onChange={(e) => setProj({ ...proj, description: e.target.value })} />
            <button type="submit" className="btn-secondary">
              <Plus className="h-4 w-4" /> Add Project
            </button>
          </form>
          <div className="space-y-2">
            {profile.projects.map((item) => (
              <div key={item.id} className="flex items-start justify-between rounded-lg border border-slate-200 p-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{item.title}</p>
                  {item.techStack && <p className="text-xs text-indigo-600">{item.techStack}</p>}
                  {item.description && <p className="text-xs text-slate-600 mt-1">{item.description}</p>}
                </div>
                <button type="button" onClick={() => candidateApi.deleteProject(item.id).then(loadProfile)} className="text-slate-400 hover:text-rose-600">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        </div>

        <div className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">Certifications</h2>
          <form onSubmit={handleAddCert} className="space-y-3">
            <input className="input-field" placeholder="Certification Name" required value={cert.name} onChange={(e) => setCert({ ...cert, name: e.target.value })} />
            <input className="input-field" placeholder="Issuing Organization" required value={cert.issuingOrganization} onChange={(e) => setCert({ ...cert, issuingOrganization: e.target.value })} />
            <div className="grid gap-3 sm:grid-cols-2">
              <input type="date" className="input-field" value={cert.issueDate} onChange={(e) => setCert({ ...cert, issueDate: e.target.value })} />
              <input className="input-field" placeholder="Credential ID" value={cert.credentialId} onChange={(e) => setCert({ ...cert, credentialId: e.target.value })} />
            </div>
            <button type="submit" className="btn-secondary">
              <Plus className="h-4 w-4" /> Add Certification
            </button>
          </form>
          <div className="space-y-2">
            {profile.certifications.map((item) => (
              <div key={item.id} className="flex items-start justify-between rounded-lg border border-slate-200 p-3">
                <div>
                  <p className="text-sm font-medium text-slate-900">{item.name}</p>
                  <p className="text-xs text-slate-600">{item.issuingOrganization} {item.issueDate ? `• ${formatDate(item.issueDate)}` : ''}</p>
                </div>
                <button type="button" onClick={() => candidateApi.deleteCertification(item.id).then(loadProfile)} className="text-slate-400 hover:text-rose-600">
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};
