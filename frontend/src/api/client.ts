import axios from 'axios';
import type {
  AdminOverviewStats,
  AuthResponse,
  DegreeProgramme,
  Faculty,
  KnowledgeLevel,
  LearningMaterial,
  LearningMode,
  Lecture,
  MaterialType,
  Quiz,
  SessionDetail,
  StudentProgressDashboard,
  Subject,
  TeachingSession,
  TeachingTurn,
  UserProfile,
} from '../types';

const API_BASE = import.meta.env.VITE_API_BASE_URL || '/api';

export const api = axios.create({
  baseURL: API_BASE,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('access_token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response?.status === 401 && !window.location.pathname.startsWith('/login')) {
      localStorage.removeItem('access_token');
      localStorage.removeItem('user_profile');
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export const authApi = {
  login: (email: string, password: string) =>
    api.post<AuthResponse>('/auth/login', { email, password }).then((r) => r.data),
  register: (payload: {
    email: string;
    password: string;
    fullName: string;
    degreeProgrammeId?: string;
    knowledgeLevel?: KnowledgeLevel;
  }) => api.post<AuthResponse>('/auth/register', payload).then((r) => r.data),
  me: () => api.get<UserProfile>('/auth/me').then((r) => r.data),
  updateProfile: (payload: {
    fullName: string;
    degreeProgrammeId?: string;
    knowledgeLevel?: KnowledgeLevel;
  }) => api.put<UserProfile>('/auth/profile', payload).then((r) => r.data),
};

export const academicsApi = {
  listFaculties: () => api.get<Faculty[]>('/academics/faculties').then((r) => r.data),
  createFaculty: (code: string, name: string) =>
    api.post<Faculty>('/academics/faculties', { code, name }).then((r) => r.data),

  listProgrammes: (facultyId?: string) =>
    api.get<DegreeProgramme[]>('/academics/programmes', { params: facultyId ? { facultyId } : {} }).then((r) => r.data),
  createProgramme: (facultyId: string, code: string, name: string) =>
    api.post<DegreeProgramme>('/academics/programmes', { facultyId, code, name }).then((r) => r.data),

  listSubjects: (programmeId?: string) =>
    api.get<Subject[]>('/academics/subjects', { params: programmeId ? { programmeId } : {} }).then((r) => r.data),
  listMySubjects: () => api.get<Subject[]>('/academics/my-subjects').then((r) => r.data),
  createSubject: (payload: {
    degreeProgrammeId: string;
    code: string;
    name: string;
    semester: number;
    academicYear: string;
    description?: string;
  }) => api.post<Subject>('/academics/subjects', payload).then((r) => r.data),
  deleteSubject: (subjectId: string) => api.delete(`/academics/subjects/${subjectId}`),

  enroll: (subjectId: string) => api.post(`/academics/subjects/${subjectId}/enroll`).then((r) => r.data),
  unenroll: (subjectId: string) => api.delete(`/academics/subjects/${subjectId}/enroll`),

  listLectures: (subjectId: string) =>
    api.get<Lecture[]>(`/academics/subjects/${subjectId}/lectures`).then((r) => r.data),
  createLecture: (payload: {
    subjectId: string;
    lectureNumber: number;
    title: string;
    description?: string;
  }) => api.post<Lecture>('/academics/lectures', payload).then((r) => r.data),
  deleteLecture: (lectureId: string) => api.delete(`/academics/lectures/${lectureId}`),
};

export const materialsApi = {
  list: (params?: { subjectId?: string; lectureId?: string }) =>
    api.get<LearningMaterial[]>('/materials', { params }).then((r) => r.data),
  upload: (payload: {
    subjectId: string;
    lectureId?: string;
    title?: string;
    materialType: MaterialType;
    file: File;
  }) => {
    const form = new FormData();
    form.append('subjectId', payload.subjectId);
    if (payload.lectureId) form.append('lectureId', payload.lectureId);
    if (payload.title) form.append('title', payload.title);
    form.append('materialType', payload.materialType);
    form.append('file', payload.file);
    return api
      .post<LearningMaterial>('/materials/upload', form, {
        headers: { 'Content-Type': 'multipart/form-data' },
      })
      .then((r) => r.data);
  },
  update: (materialId: string, payload: { title?: string; materialType?: MaterialType; active?: boolean }) =>
    api.put<LearningMaterial>(`/materials/${materialId}`, payload).then((r) => r.data),
  reprocess: (materialId: string) =>
    api.post<LearningMaterial>(`/materials/${materialId}/reprocess`).then((r) => r.data),
  delete: (materialId: string) => api.delete(`/materials/${materialId}`),
};

export const teachingApi = {
  startSession: (payload: {
    subjectId: string;
    lectureId?: string;
    learningMode: LearningMode;
    topic?: string;
  }) => api.post<SessionDetail>('/teaching/sessions', payload).then((r) => r.data),
  listSessions: (subjectId?: string) =>
    api.get<TeachingSession[]>('/teaching/sessions', { params: subjectId ? { subjectId } : {} }).then((r) => r.data),
  getSession: (sessionId: string) =>
    api.get<SessionDetail>(`/teaching/sessions/${sessionId}`).then((r) => r.data),
  sendMessage: (sessionId: string, message: string) =>
    api.post<TeachingTurn>(`/teaching/sessions/${sessionId}/messages`, { message }).then((r) => r.data),
  changeMode: (sessionId: string, learningMode: LearningMode) =>
    api.patch<TeachingSession>(`/teaching/sessions/${sessionId}/mode`, { learningMode }).then((r) => r.data),
  completeSession: (sessionId: string) =>
    api.post<TeachingSession>(`/teaching/sessions/${sessionId}/complete`).then((r) => r.data),
};

export const quizApi = {
  generate: (payload: {
    subjectId: string;
    lectureId?: string;
    mode?: LearningMode;
    topic?: string;
    mcqCount: number;
    structuredCount: number;
  }) => api.post<Quiz>('/assessments/quizzes/generate', payload).then((r) => r.data),
  listMyQuizzes: (subjectId?: string) =>
    api.get<Quiz[]>('/assessments/quizzes', { params: subjectId ? { subjectId } : {} }).then((r) => r.data),
  getQuiz: (quizId: string) => api.get<Quiz>(`/assessments/quizzes/${quizId}`).then((r) => r.data),
  submitQuiz: (quizId: string, answers: Array<{ questionId: string; answer: string }>) =>
    api.post<Quiz>(`/assessments/quizzes/${quizId}/submit`, { answers }).then((r) => r.data),
};

export const analyticsApi = {
  getMyProgress: () => api.get<StudentProgressDashboard>('/learning/progress').then((r) => r.data),
  getAdminOverview: () => api.get<AdminOverviewStats>('/learning/admin/overview').then((r) => r.data),
};
