import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { zodResolver } from '@hookform/resolvers/zod';
import { Loader2, UserPlus } from 'lucide-react';
import { registerSchema, type RegisterFormValues } from '../../schemas/authSchemas';
import { useAuth, useToast } from '../../hooks';
import { extractApiError } from '../../utils/errors';

export const RegisterPage: React.FC = () => {
  const { register: registerUser } = useAuth();
  const { showToast } = useToast();
  const navigate = useNavigate();
  const [serverError, setServerError] = useState<string | null>(null);

  const {
    register,
    watch,
    setValue,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<RegisterFormValues>({
    resolver: zodResolver(registerSchema),
    defaultValues: { role: 'CANDIDATE' },
  });

  const selectedRole = watch('role');

  const onSubmit = async (values: RegisterFormValues) => {
    setServerError(null);
    try {
      const user = await registerUser(values);
      showToast('Account created successfully', 'success');
      navigate(user.role === 'RECRUITER' ? '/recruiter/dashboard' : '/candidate/dashboard');
    } catch (err) {
      setServerError(extractApiError(err, 'Registration failed').message);
    }
  };

  return (
    <div className="min-h-[calc(100vh-8rem)] flex items-center justify-center px-4 py-12">
      <div className="card w-full max-w-lg p-8 space-y-6">
        <div className="text-center space-y-2">
          <div className="mx-auto flex h-11 w-11 items-center justify-center rounded-xl bg-indigo-600 text-white">
            <UserPlus className="h-5 w-5" />
          </div>
          <h1 className="text-2xl font-bold text-slate-900">Create your HireFlow account</h1>
          <p className="text-sm text-slate-500">Choose Candidate or Recruiter to get started</p>
        </div>

        <div className="grid grid-cols-2 gap-2 rounded-lg bg-slate-100 p-1">
          {(['CANDIDATE', 'RECRUITER'] as const).map((role) => (
            <button
              key={role}
              type="button"
              onClick={() => setValue('role', role)}
              className={`rounded-md py-2 text-sm font-medium transition-colors ${
                selectedRole === role
                  ? 'bg-white text-slate-900 shadow-sm'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {role === 'CANDIDATE' ? 'Candidate' : 'Recruiter'}
            </button>
          ))}
        </div>

        {serverError && (
          <div className="rounded-lg border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
            {serverError}
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          <div className="grid gap-4 sm:grid-cols-2">
            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-slate-700 mb-1">Full Name</label>
              <input className="input-field" placeholder="Aarav Sharma" {...register('fullName')} />
              {errors.fullName && (
                <p className="mt-1 text-xs text-rose-600">{errors.fullName.message}</p>
              )}
            </div>

            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-slate-700 mb-1">Email</label>
              <input
                type="email"
                className="input-field"
                placeholder="aarav@example.com"
                {...register('email')}
              />
              {errors.email && <p className="mt-1 text-xs text-rose-600">{errors.email.message}</p>}
            </div>

            <div className="sm:col-span-2">
              <label className="block text-sm font-medium text-slate-700 mb-1">Password</label>
              <input
                type="password"
                className="input-field"
                placeholder="Min 8 chars, upper, lower, digit & symbol"
                {...register('password')}
              />
              {errors.password && (
                <p className="mt-1 text-xs text-rose-600">{errors.password.message}</p>
              )}
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700 mb-1">Phone (optional)</label>
              <input className="input-field" placeholder="+91 9876543210" {...register('phone')} />
            </div>

            {selectedRole === 'CANDIDATE' ? (
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-1">
                  Location (optional)
                </label>
                <input className="input-field" placeholder="Bengaluru" {...register('location')} />
              </div>
            ) : (
              <div>
                <label className="block text-sm font-medium text-slate-700 mb-1">
                  Job Title (optional)
                </label>
                <input
                  className="input-field"
                  placeholder="Technical Recruiter"
                  {...register('jobTitle')}
                />
              </div>
            )}

            {selectedRole === 'RECRUITER' && (
              <div className="sm:col-span-2">
                <label className="block text-sm font-medium text-slate-700 mb-1">
                  Company Name (creates or joins company)
                </label>
                <input
                  className="input-field"
                  placeholder="Acme Technologies"
                  {...register('companyName')}
                />
              </div>
            )}
          </div>

          <button type="submit" disabled={isSubmitting} className="btn-primary w-full py-2.5">
            {isSubmitting && <Loader2 className="h-4 w-4 animate-spin" />}
            {isSubmitting ? 'Creating account...' : 'Create Account'}
          </button>
        </form>

        <p className="text-center text-sm text-slate-600">
          Already have an account?{' '}
          <Link to="/login" className="font-medium text-indigo-600 hover:text-indigo-700">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
};
