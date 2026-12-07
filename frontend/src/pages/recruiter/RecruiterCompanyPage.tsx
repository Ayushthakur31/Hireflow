import React, { useEffect, useState } from 'react';
import { Building2, Save, ShieldCheck, Users } from 'lucide-react';
import { recruiterCompanyApi } from '../../services/api/recruiterCompanyApi';
import { useToast } from '../../hooks';
import { ErrorState, LoadingState, StatusBadge } from '../../components/ui';
import { extractApiError } from '../../utils/errors';
import type { Company, RecruiterProfile } from '../../types';

export const RecruiterCompanyPage: React.FC = () => {
  const { showToast } = useToast();
  const [recruiter, setRecruiter] = useState<RecruiterProfile | null>(null);
  const [team, setTeam] = useState<RecruiterProfile[]>([]);
  const [allCompanies, setAllCompanies] = useState<Company[]>([]);
  const [selectedJoinCompanyId, setSelectedJoinCompanyId] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const [recForm, setRecForm] = useState({ fullName: '', jobTitle: '', phone: '', department: '' });
  const [compForm, setCompForm] = useState({
    name: '',
    industry: '',
    companySize: '',
    website: '',
    headquarters: '',
    description: '',
    logoUrl: '',
  });

  const load = async () => {
    setLoading(true);
    setError(null);
    try {
      const [me, companiesPage] = await Promise.all([
        recruiterCompanyApi.getMyRecruiter(),
        recruiterCompanyApi.listCompanies(undefined, false, 0, 50),
      ]);
      setRecruiter(me);
      setAllCompanies(companiesPage.content);
      setRecForm({
        fullName: me.fullName || '',
        jobTitle: me.jobTitle || '',
        phone: me.phone || '',
        department: me.department || '',
      });
      if (me.company) {
        setCompForm({
          name: me.company.name || '',
          industry: me.company.industry || '',
          companySize: me.company.companySize || '',
          website: me.company.website || '',
          headquarters: me.company.headquarters || '',
          description: me.company.description || '',
          logoUrl: me.company.logoUrl || '',
        });
        const colleagues = await recruiterCompanyApi.getMyCompanyRecruiters();
        setTeam(colleagues);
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

  const handleSaveRecruiter = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      await recruiterCompanyApi.updateMyRecruiter(recForm);
      showToast('Recruiter profile updated', 'success');
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleSaveCompany = async (e: React.FormEvent) => {
    e.preventDefault();
    try {
      if (recruiter?.company) {
        await recruiterCompanyApi.updateCompany(recruiter.company.id, compForm);
        showToast('Company profile updated', 'success');
      } else {
        await recruiterCompanyApi.createCompany(compForm);
        showToast('Company created and linked to your profile', 'success');
      }
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleRequestVerification = async () => {
    if (!recruiter?.company) return;
    try {
      await recruiterCompanyApi.submitVerification(recruiter.company.id);
      showToast('Company verification request submitted', 'success');
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  const handleJoinCompany = async () => {
    if (!selectedJoinCompanyId) return;
    try {
      await recruiterCompanyApi.associateCompany(Number(selectedJoinCompanyId));
      showToast('Associated with company', 'success');
      await load();
    } catch (err) {
      showToast(extractApiError(err).message, 'error');
    }
  };

  if (loading) return <LoadingState message="Loading company & recruiter profile..." />;
  if (error || !recruiter) return <ErrorState message={error || 'Unable to load'} onRetry={load} />;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-slate-900">Company &amp; Recruiter Profile</h1>
        <p className="text-sm text-slate-500">Manage your recruiter profile, company details, and verification status</p>
      </div>

      <div className="grid gap-6 lg:grid-cols-2">
        <form onSubmit={handleSaveRecruiter} className="card p-6 space-y-4">
          <h2 className="text-base font-semibold text-slate-900">My Recruiter Profile</h2>
          <div className="space-y-3">
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Full Name</label>
              <input className="input-field" required value={recForm.fullName} onChange={(e) => setRecForm({ ...recForm, fullName: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Job Title / Designation</label>
              <input className="input-field" value={recForm.jobTitle} onChange={(e) => setRecForm({ ...recForm, jobTitle: e.target.value })} />
            </div>
            <div className="grid gap-3 sm:grid-cols-2">
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Department</label>
                <input className="input-field" value={recForm.department} onChange={(e) => setRecForm({ ...recForm, department: e.target.value })} />
              </div>
              <div>
                <label className="block text-xs font-medium text-slate-600 mb-1">Phone</label>
                <input className="input-field" value={recForm.phone} onChange={(e) => setRecForm({ ...recForm, phone: e.target.value })} />
              </div>
            </div>
          </div>
          <button type="submit" className="btn-primary">
            <Save className="h-4 w-4" /> Save Recruiter Profile
          </button>

          {!recruiter.company && allCompanies.length > 0 && (
            <div className="pt-4 border-t border-slate-200 space-y-2">
              <p className="text-xs font-semibold text-slate-700">Or join an existing company</p>
              <div className="flex gap-2">
                <select className="input-field" value={selectedJoinCompanyId} onChange={(e) => setSelectedJoinCompanyId(e.target.value)}>
                  <option value="">Select company...</option>
                  {allCompanies.map((c) => (
                    <option key={c.id} value={c.id}>{c.name}</option>
                  ))}
                </select>
                <button type="button" onClick={handleJoinCompany} className="btn-secondary shrink-0">Join</button>
              </div>
            </div>
          )}
        </form>

        <form onSubmit={handleSaveCompany} className="card p-6 space-y-4">
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2">
              <Building2 className="h-5 w-5 text-indigo-600" />
              <h2 className="text-base font-semibold text-slate-900">
                {recruiter.company ? 'Company Profile' : 'Create New Company'}
              </h2>
            </div>
            {recruiter.company && <StatusBadge value={recruiter.company.verificationStatus} />}
          </div>

          <div className="grid gap-3 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-slate-600 mb-1">Company Name</label>
              <input className="input-field" required value={compForm.name} onChange={(e) => setCompForm({ ...compForm, name: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Industry</label>
              <input className="input-field" value={compForm.industry} onChange={(e) => setCompForm({ ...compForm, industry: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Company Size</label>
              <input className="input-field" placeholder="e.g. 51-200" value={compForm.companySize} onChange={(e) => setCompForm({ ...compForm, companySize: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Website</label>
              <input className="input-field" placeholder="https://..." value={compForm.website} onChange={(e) => setCompForm({ ...compForm, website: e.target.value })} />
            </div>
            <div>
              <label className="block text-xs font-medium text-slate-600 mb-1">Headquarters</label>
              <input className="input-field" value={compForm.headquarters} onChange={(e) => setCompForm({ ...compForm, headquarters: e.target.value })} />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-slate-600 mb-1">Logo URL</label>
              <input className="input-field" value={compForm.logoUrl} onChange={(e) => setCompForm({ ...compForm, logoUrl: e.target.value })} />
            </div>
            <div className="sm:col-span-2">
              <label className="block text-xs font-medium text-slate-600 mb-1">Description</label>
              <textarea rows={3} className="input-field" value={compForm.description} onChange={(e) => setCompForm({ ...compForm, description: e.target.value })} />
            </div>
          </div>

          <div className="flex flex-wrap gap-2">
            <button type="submit" className="btn-primary">
              <Save className="h-4 w-4" /> {recruiter.company ? 'Update Company' : 'Create Company'}
            </button>
            {recruiter.company && recruiter.company.verificationStatus !== 'VERIFIED' && (
              <button type="button" onClick={handleRequestVerification} className="btn-secondary">
                <ShieldCheck className="h-4 w-4" /> Request Verification
              </button>
            )}
          </div>
        </form>
      </div>

      {team.length > 0 && (
        <div className="card p-6 space-y-3">
          <div className="flex items-center gap-2">
            <Users className="h-4 w-4 text-slate-500" />
            <h2 className="text-base font-semibold text-slate-900">Company Recruiters ({team.length})</h2>
          </div>
          <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3">
            {team.map((member) => (
              <div key={member.id} className="rounded-lg border border-slate-200 p-3">
                <p className="text-sm font-medium text-slate-900">{member.fullName}</p>
                <p className="text-xs text-slate-500">{member.jobTitle || 'Recruiter'} {member.department ? `• ${member.department}` : ''}</p>
                <p className="text-xs text-slate-400 mt-1">{member.email}</p>
              </div>
            ))}
          </div>
        </div>
      )}
    </div>
  );
};
