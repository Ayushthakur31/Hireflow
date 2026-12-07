import { z } from 'zod';

export const loginSchema = z.object({
  email: z.string().email('Enter a valid email address'),
  password: z.string().min(1, 'Password is required'),
});

export const registerSchema = z.object({
  fullName: z.string().min(2, 'Full name must be at least 2 characters').max(150),
  email: z.string().email('Enter a valid email address').max(180),
  password: z
    .string()
    .min(8, 'Password must be at least 8 characters')
    .regex(
      /^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[@$!%*?&#^()_+\-=]).+$/,
      'Include uppercase, lowercase, number, and special character',
    ),
  role: z.enum(['CANDIDATE', 'RECRUITER']),
  phone: z.string().max(30).optional(),
  location: z.string().max(180).optional(),
  companyName: z.string().max(180).optional(),
  jobTitle: z.string().max(120).optional(),
});

export type LoginFormValues = z.infer<typeof loginSchema>;
export type RegisterFormValues = z.infer<typeof registerSchema>;
