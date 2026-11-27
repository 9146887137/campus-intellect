export interface ActionMetadata {
  entity?: string;
  intent?: string;
  templateRoute?: string;
  description?: string;
  bindingData?: any;
}

export interface ChatMessage {
  id: string;
  text: string;
  sender: 'user' | 'assistant';
  timestamp: Date;
  templateRoute?: string;
  bindingData?: any;
  isWelcomeMessage?: boolean;
  actionMetadata?: ActionMetadata;
}

export interface ChatResponse {
  message: string;
  templateRoute?: string;
  bindingData?: any;
  actionMetadata?: ActionMetadata;
}

export interface Task {
  id: string;
  title: string;
  teacherName: string;
  className: string;
  department: string;
  fromTime: string;
  toTime: string;
  date: string;
  status: string;
  priority: string;
  /** Set when task is backed by LECTURE_PLAN */
  lecturePlanId?: number;
  teacherResponse?: string;
  teacherQuery?: string;
  subtasks?: { title: string; sortOrder: number }[];
  syllabusUnit?: string;
}

