export type Role = 'ROLE_STUDENT' | 'ROLE_ADMIN' | 'ROLE_SUPER_ADMIN';

export interface ApiResponse<T> {
  success: boolean;
  message: string;
  data: T;
  meta?: {
    page?: number;
    size?: number;
    totalElements?: number;
    totalPages?: number;
    last?: boolean;
    fieldErrors?: Record<string, string>;
    [key: string]: unknown;
  };
  timestamp?: string;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface UserSummary {
  id: number;
  name: string;
  email: string;
  role: Role;
  profilePicture?: string;
}

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  user: UserSummary;
}

export interface StudentProfile {
  id: number;
  userId: number;
  name: string;
  email: string;
  rollNumber: string;
  department: string;
  course?: string;
  graduationYear?: number;
  batch: string;
  semester: number;
  cgpa?: number;
  tenthPercentage?: number;
  twelfthPercentage?: number;
  backlogs?: number;
  phoneNumber?: string;
  dateOfBirth?: string;
  gender?: string;
  address?: string;
  linkedinUrl?: string;
  githubUrl?: string;
  portfolioUrl?: string;
  resumeUrl?: string;
  skills?: string;
  isPlacementEligible: boolean;
  isPlaced: boolean;
  placedCompany?: string;
  placedCtc?: number;
  placedDate?: string;
}

export interface StudentDashboard {
  totalApplied: number;
  shortlisted: number;
  offersReceived: number;
  rejected: number;
  eligibleDrives: number;
  isPlaced: boolean;
  placedCompany?: string;
  placedCtc?: number;
}

export interface AdminDashboard {
  totalStudents: number;
  placedStudents: number;
  unplacedEligibleStudents: number;
  totalDrives: number;
  activeDrives: number;
  totalCompanies: number;
  totalApplications: number;
  placementPercentage: number;
  averageCTC?: number;
  highestCTC?: number;
  placedByDepartment: Record<string, number>;
  applicationsByStatus: Record<string, number>;
}

export interface Company {
  id: number;
  name: string;
  description?: string;
  websiteUrl?: string;
  industry?: string;
  headquarters?: string;
  contactEmail?: string;
  contactPerson?: string;
  contactPhone?: string;
  recruiterDesignation?: string;
  companySize?: string;
  verificationStatus: 'PENDING' | 'VERIFIED' | 'REJECTED';
  verificationRemarks?: string;
  isActive: boolean;
  totalDrives: number;
}

export interface Drive {
  id: number;
  companyId: number;
  companyName: string;
  companyIndustry?: string;
  jobRole: string;
  jobDescription?: string;
  jobType: string;
  location?: string;
  ctcOffered?: number;
  stipend?: number;
  minCgpa?: number;
  maxBacklogs?: number;
  eligibleDepartments?: string;
  eligibleBatches?: string;
  eligibleCourses?: string;
  eligibleGraduationYears?: string;
  requiredDocuments?: string;
  applicationStartDate?: string;
  registrationDeadline?: string;
  driveDate?: string;
  skillsRequired?: string;
  status: string;
  roundsInfo?: string;
  maxApplications?: number;
  totalApplications: number;
  alreadyApplied?: boolean;
}

export interface Application {
  id: number;
  studentId: number;
  studentName: string;
  rollNumber: string;
  department: string;
  driveId: number;
  companyName: string;
  jobRole: string;
  jobType: string;
  status: string;
  currentRound?: string;
  aptitudeScore?: number;
  adminRemarks?: string;
  offerCtc?: number;
  rejectionReason?: string;
  interviewDate?: string;
  appliedAt: string;
  updatedAt: string;
}

export interface ApplicationStatusHistory {
  id: number;
  applicationId: number;
  fromStatus?: string;
  toStatus: string;
  changedByName: string;
  remarks?: string;
  changedAt: string;
}

export interface InterviewSchedule {
  id: number;
  applicationId: number;
  studentId: number;
  studentName: string;
  rollNumber: string;
  driveId: number;
  companyName: string;
  jobRole: string;
  roundNumber: number;
  roundName: string;
  roundType: string;
  scheduledAt: string;
  durationMinutes?: number;
  locationOrLink: string;
  interviewerName?: string;
  interviewerEmail?: string;
  status: string;
  score?: number;
  feedback?: string;
}

export interface Offer {
  id: number;
  applicationId: number;
  studentId: number;
  studentName: string;
  rollNumber: string;
  driveId: number;
  companyName: string;
  roleTitle: string;
  ctc: number;
  baseSalary?: number;
  joiningBonus?: number;
  location?: string;
  joiningDate?: string;
  offerExpiryDate?: string;
  status: 'PENDING' | 'ACCEPTED' | 'DECLINED' | 'EXPIRED' | 'REVOKED';
  studentRemarks?: string;
  adminRemarks?: string;
  respondedAt?: string;
  createdAt: string;
}

export interface StudentDocument {
  id: number;
  studentId: number;
  studentName: string;
  rollNumber: string;
  documentType: string;
  title: string;
  fileName: string;
  contentType: string;
  fileSizeBytes: number;
  verificationStatus: 'PENDING' | 'VERIFIED' | 'REJECTED';
  verificationRemarks?: string;
  uploadedAt: string;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  isRead: boolean;
  notificationType?: string;
  createdAt: string;
}

export interface SystemSetting {
  id: number;
  settingKey: string;
  settingValue: string;
  description?: string;
}
