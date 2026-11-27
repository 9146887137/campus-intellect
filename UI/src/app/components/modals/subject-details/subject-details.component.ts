import { Component, OnInit, OnDestroy, OnChanges, SimpleChanges, Input } from '@angular/core';
import { TemplateRouterService } from '../../../services/template-router.service';
import { firstAiScalar } from '../../../utils/ai-binding-prefill';

export interface ExamHistory {
  id: string;
  examType: string;
  date: string;
  marksObtained: number;
  totalMarks: number;
  percentage: number;
  grade: string;
  remarks?: string;
}

export interface SubjectTask {
  id: string;
  title: string;
  description: string;
  dueDate: string;
  status: 'completed' | 'pending' | 'not_started';
  priority: 'high' | 'medium' | 'low';
  type: 'assignment' | 'project' | 'quiz' | 'homework';
}

export interface PerformanceMetric {
  label: string;
  value: number;
  maxValue: number;
  percentage: number;
  trend?: 'up' | 'down' | 'stable';
}

export interface UpcomingActivity {
  id: string;
  title: string;
  type: 'exam' | 'assignment' | 'lecture' | 'lab';
  date: string;
  time: string;
  description: string;
}

@Component({
  selector: 'app-subject-details',
  templateUrl: './subject-details.component.html',
  styleUrls: ['./subject-details.component.scss']
})
export class SubjectDetailsComponent implements OnInit, OnDestroy, OnChanges {
  @Input() bindingData: any;

  subject: any = {};
  examHistory: ExamHistory[] = [];
  tasks: SubjectTask[] = [];
  performanceMetrics: PerformanceMetric[] = [];
  upcomingActivities: UpcomingActivity[] = [];
  taskFilter: 'all' | 'completed' | 'pending' | 'not_started' = 'all';

  constructor(private templateRouter: TemplateRouterService) {}

  ngOnInit(): void {
    document.body.style.overflow = 'hidden';
    this.applySubjectFromBinding();
    this.loadData();
  }

  ngOnChanges(changes: SimpleChanges): void {
    if (changes['bindingData']) {
      this.applySubjectFromBinding();
    }
  }

  private applySubjectFromBinding(): void {
    const b = this.bindingData;
    const name =
      (b && firstAiScalar(b, 'subjectName', 'subject', 'title', 'name')) ||
      b?.subject ||
      'Data Structures';
    const teacher =
      (b && firstAiScalar(b, 'teacher', 'teacherName')) || b?.teacher || 'Dr. Priya Sharma';
    const room = (b && firstAiScalar(b, 'room', 'venue')) || b?.room || 'CSE-101';
    const type = (b && firstAiScalar(b, 'type', 'sessionType')) || b?.type || 'Lecture';
    const department =
      (b && firstAiScalar(b, 'department', 'departmentCode')) || b?.department || 'CSE';
    const className =
      (b && firstAiScalar(b, 'className', 'classInfo')) || b?.className || '2nd Year A';
    const code = (b && firstAiScalar(b, 'code', 'subjectCode')) || b?.code || 'CS201';
    const creditsRaw = b ? firstAiScalar(b, 'credits') : null;
    const credits =
      creditsRaw !== null && !Number.isNaN(Number(creditsRaw)) ? Number(creditsRaw) : 4;
    const desc =
      (b && firstAiScalar(b, 'description', 'summary')) ||
      b?.description ||
      'Introduction to data structures and algorithms including arrays, linked lists, stacks, queues, trees, and graphs.';
    this.subject = {
      name,
      teacher,
      room,
      type,
      department,
      className,
      code,
      credits,
      description: desc,
    };
  }

  ngOnDestroy(): void {
    document.body.style.overflow = '';
  }

  loadData(): void {
    // Load exam history
    this.examHistory = [
      {
        id: '1',
        examType: 'Mid-Term Exam',
        date: '2024-11-15',
        marksObtained: 85,
        totalMarks: 100,
        percentage: 45,
        grade: 'A',
        remarks: 'Excellent performance'
      },
      {
        id: '2',
        examType: 'Quiz 1',
        date: '2024-10-20',
        marksObtained: 78,
        totalMarks: 100,
        percentage: 78,
        grade: 'B+',
        remarks: 'Good work'
      },
      {
        id: '3',
        examType: 'Assignment 1',
        date: '2024-10-05',
        marksObtained: 92,
        totalMarks: 100,
        percentage: 92,
        grade: 'A+',
        remarks: 'Outstanding'
      },
      {
        id: '4',
        examType: 'Quiz 2',
        date: '2024-11-05',
        marksObtained: 88,
        totalMarks: 100,
        percentage: 88,
        grade: 'A',
        remarks: 'Well done'
      }
    ];

    // Load tasks
    this.tasks = [
      {
        id: '1',
        title: 'Binary Tree Implementation',
        description: 'Implement binary tree with insertion, deletion, and traversal methods',
        dueDate: '2024-12-30',
        status: 'pending',
        priority: 'high',
        type: 'assignment'
      },
      {
        id: '2',
        title: 'Graph Algorithms Project',
        description: 'Implement BFS and DFS algorithms with visualization',
        dueDate: '2025-01-10',
        status: 'not_started',
        priority: 'high',
        type: 'project'
      },
      {
        id: '3',
        title: 'Stack and Queue Quiz',
        description: 'Online quiz on stack and queue operations',
        dueDate: '2024-12-25',
        status: 'completed',
        priority: 'medium',
        type: 'quiz'
      },
      {
        id: '4',
        title: 'Linked List Homework',
        description: 'Practice problems on linked list operations',
        dueDate: '2024-12-20',
        status: 'completed',
        priority: 'low',
        type: 'homework'
      },
      {
        id: '5',
        title: 'Hash Table Assignment',
        description: 'Implement hash table with collision handling',
        dueDate: '2025-01-05',
        status: 'pending',
        priority: 'medium',
        type: 'assignment'
      }
    ];

    // Load performance metrics
    const overallPercentage = this.calculateOverallPercentage();
    this.performanceMetrics = [
      {
        label: 'Overall Performance',
        value: overallPercentage,
        maxValue: 100,
        percentage: overallPercentage,
        trend: 'up'
      },
      {
        label: 'Attendance',
        value: 45,
        maxValue: 50,
        percentage: 45,
        trend: 'stable'
      },
      {
        label: 'Assignments',
        value: 8,
        maxValue: 10,
        percentage: 80,
        trend: 'up'
      },
      {
        label: 'Quizzes',
        value: 83,
        maxValue: 100,
        percentage: 83,
        trend: 'up'
      }
    ];

    // Load upcoming activities
    this.upcomingActivities = [
      {
        id: '1',
        title: 'Final Exam',
        type: 'exam',
        date: '2025-01-20',
        time: '09:00 AM',
        description: 'Comprehensive final examination covering all topics'
      },
      {
        id: '2',
        title: 'Graph Algorithms Lecture',
        type: 'lecture',
        date: '2024-12-30',
        time: '09:00 AM',
        description: 'Introduction to graph algorithms and their applications'
      },
      {
        id: '3',
        title: 'Data Structures Lab',
        type: 'lab',
        date: '2025-01-02',
        time: '11:00 AM',
        description: 'Hands-on practice with tree and graph implementations'
      },
      {
        id: '4',
        title: 'Project Submission',
        type: 'assignment',
        date: '2025-01-10',
        time: '11:59 PM',
        description: 'Submit Graph Algorithms Project'
      }
    ];
  }

  calculateOverallPercentage(): number {
    if (this.examHistory.length === 0) return 0;
    const total = this.examHistory.reduce((sum, exam) => sum + exam.percentage, 0);
    return Math.round(total / this.examHistory.length);
  }

  getFilteredTasks(): SubjectTask[] {
    if (this.taskFilter === 'all') {
      return this.tasks;
    }
    return this.tasks.filter(task => task.status === this.taskFilter);
  }

  getTaskCountByStatus(status: string): number {
    return this.tasks.filter(task => task.status === status).length;
  }

  getStatusColor(status: string): string {
    switch (status) {
      case 'completed':
        return '#10b981';
      case 'pending':
        return '#f59e0b';
      case 'not_started':
        return '#ef4444';
      default:
        return '#6b7280';
    }
  }

  getPriorityColor(priority: string): string {
    switch (priority) {
      case 'high':
        return '#ef4444';
      case 'medium':
        return '#f59e0b';
      case 'low':
        return '#10b981';
      default:
        return '#6b7280';
    }
  }

  getTypeIcon(type: string): string {
    switch (type) {
      case 'exam':
        return 'quiz';
      case 'assignment':
        return 'assignment';
      case 'lecture':
        return 'menu_book';
      case 'lab':
        return 'science';
      case 'project':
        return 'folder';
      case 'quiz':
        return 'quiz';
      case 'homework':
        return 'description';
      default:
        return 'event';
    }
  }

  getGradeColor(grade: string): string {
    if (grade.startsWith('A')) return '#10b981';
    if (grade.startsWith('B')) return '#3b82f6';
    if (grade.startsWith('C')) return '#f59e0b';
    return '#ef4444';
  }

  getMetricColor(percentage: number): string {
    if (percentage >= 75 && percentage <= 100) {
      return '#10b981'; // Green
    } else if (percentage >= 60 && percentage < 75) {
      return '#f59e0b'; // Orange/Yellow
    } else if (percentage >= 35 && percentage < 60) {
      return '#fbbf24'; // Yellow
    } else if (percentage >= 10 && percentage < 35) {
      return '#ef4444'; // Red
    } else {
      return '#6b7280'; // Gray for below 10
    }
  }

  getMetricGradient(percentage: number): string {
    if (percentage >= 75 && percentage <= 100) {
      return 'linear-gradient(135deg, #10b981 0%, #059669 100%)'; // Green gradient
    } else if (percentage >= 60 && percentage < 75) {
      return 'linear-gradient(135deg, #f59e0b 0%, #d97706 100%)'; // Orange gradient
    } else if (percentage >= 35 && percentage < 60) {
      return 'linear-gradient(135deg, #fbbf24 0%, #f59e0b 100%)'; // Yellow gradient
    } else if (percentage >= 10 && percentage < 35) {
      return 'linear-gradient(135deg, #ef4444 0%, #dc2626 100%)'; // Red gradient
    } else {
      return 'linear-gradient(135deg, #6b7280 0%, #4b5563 100%)'; // Gray gradient
    }
  }

  close(): void {
    this.templateRouter.close('subject-details');
  }

  setTaskFilter(filter: 'all' | 'completed' | 'pending' | 'not_started'): void {
    this.taskFilter = filter;
  }
}

