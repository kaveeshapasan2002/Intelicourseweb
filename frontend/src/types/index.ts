export type Role = 'STUDENT' | 'LECTURER' | 'ADMIN';
export type KnowledgeLevel = 'BEGINNER' | 'INTERMEDIATE' | 'ADVANCED';
export type MaterialType = 'LECTURE_SLIDES' | 'LECTURE_NOTES' | 'TUTORIAL' | 'LAB_SHEET' | 'REFERENCE';
export type ProcessingStatus = 'PENDING' | 'PROCESSING' | 'COMPLETED' | 'FAILED';
export type LearningMode = 'LEARN' | 'EXPLAIN' | 'PRACTICE' | 'QUIZ' | 'REVISION' | 'EXAM_PREP';
export type SessionStatus = 'ACTIVE' | 'COMPLETED';
export type MessageSender = 'STUDENT' | 'AI_TEACHER';
export type QuestionType = 'MCQ' | 'STRUCTURED';
export type QuizStatus = 'IN_PROGRESS' | 'SUBMITTED';

export interface UserProfile {
  id: string;
  email: string;
  fullName: string;
  role: Role;
  degreeProgrammeId: string | null;
  degreeProgrammeName: string | null;
  knowledgeLevel: KnowledgeLevel;
  createdAt: string;
}

export interface AuthResponse {
  accessToken: string;
  tokenType: string;
  expiresInMs: number;
  user: UserProfile;
}

export interface Faculty {
  id: string;
  code: string;
  name: string;
  createdAt: string;
}

export interface DegreeProgramme {
  id: string;
  facultyId: string;
  facultyName: string;
  code: string;
  name: string;
  createdAt: string;
}

export interface Subject {
  id: string;
  degreeProgrammeId: string;
  degreeProgrammeName: string;
  facultyName: string;
  code: string;
  name: string;
  semester: number;
  academicYear: string;
  description: string | null;
  enrolled: boolean;
  lectureCount: number;
  createdAt: string;
}

export interface Lecture {
  id: string;
  subjectId: string;
  subjectCode: string;
  subjectName: string;
  lectureNumber: number;
  title: string;
  description: string | null;
  createdAt: string;
}

export interface LearningMaterial {
  id: string;
  subjectId: string;
  subjectCode: string;
  subjectName: string;
  lectureId: string | null;
  lectureNumber: number | null;
  lectureTitle: string | null;
  uploadedByName: string;
  title: string;
  fileName: string;
  fileSizeBytes: number;
  materialType: MaterialType;
  processingStatus: ProcessingStatus;
  errorMessage: string | null;
  pageCount: number;
  chunkCount: number;
  active: boolean;
  deduplicated: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface Citation {
  materialId: string | null;
  documentName: string;
  title: string;
  lectureNumber: number | null;
  pageNumber: number | null;
  excerpt: string;
  score: number | null;
}

export interface ChatMessage {
  id: string;
  sender: MessageSender;
  content: string;
  citations: Citation[];
  groundedInMaterials: boolean;
  createdAt: string;
}

export interface TeachingSession {
  id: string;
  subjectId: string;
  subjectCode: string;
  subjectName: string;
  lectureId: string | null;
  lectureNumber: number | null;
  lectureTitle: string | null;
  learningMode: LearningMode;
  topic: string | null;
  status: SessionStatus;
  messageCount: number;
  startedAt: string;
  lastActiveAt: string;
}

export interface SessionDetail {
  session: TeachingSession;
  messages: ChatMessage[];
}

export interface TeachingTurn {
  studentMessage: ChatMessage;
  aiMessage: ChatMessage;
}

export interface QuizQuestion {
  id: string;
  questionOrder: number;
  questionType: QuestionType;
  questionText: string;
  options: string[];
  topicTag: string | null;
  maxScore: number;
  studentAnswer: string | null;
  correctAnswer: string | null;
  score: number | null;
  isCorrect: boolean | null;
  aiFeedback: string | null;
}

export interface Quiz {
  id: string;
  subjectId: string;
  subjectCode: string;
  subjectName: string;
  lectureId: string | null;
  lectureTitle: string | null;
  title: string;
  mode: LearningMode;
  status: QuizStatus;
  totalScore: number;
  maxScore: number;
  percentage: number;
  createdAt: string;
  completedAt: string | null;
  questions: QuizQuestion[];
}

export interface TopicMastery {
  id: string;
  subjectId: string;
  subjectCode: string;
  subjectName: string;
  lectureId: string | null;
  topicName: string;
  masteryScore: number;
  sessionsCount: number;
  quizAttempts: number;
  correctCount: number;
  strengthLevel: 'STRONG' | 'DEVELOPING' | 'WEAK';
  lastPracticedAt: string;
}

export interface StudyRecommendation {
  subjectId: string;
  subjectCode: string;
  lectureId: string | null;
  topic: string;
  recommendedMode: LearningMode;
  reason: string;
}

export interface StudentProgressDashboard {
  enrolledSubjectsCount: number;
  totalSessionsCount: number;
  completedSessionsCount: number;
  quizzesCompletedCount: number;
  averageQuizPercentage: number;
  topicMasteries: TopicMastery[];
  weakTopics: TopicMastery[];
  strongTopics: TopicMastery[];
  recommendations: StudyRecommendation[];
}

export interface AdminOverviewStats {
  totalStudents: number;
  totalLecturers: number;
  totalSubjects: number;
  totalMaterials: number;
  indexedMaterials: number;
  processingMaterials: number;
  failedMaterials: number;
  totalTeachingSessions: number;
  totalQuizzesCompleted: number;
}
