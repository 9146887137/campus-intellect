# Academics schema (class → subject → subject teacher)

This describes how **Department Academics** and **Lecture planner** tie together. Tables use the existing JPA model; run your DB migrations / DDL separately (`ddl-auto=none` in this project).

## Core relationships

```
INSTITUTION
    └── DEPARTMENT
            └── CLASS_INFO (CLASS_FK → DEPARTMENT_FK optional but used for department-scoped classes)
                    └── SUBJECT (CLASS_FK → CLASS_INFO.ID)
                            └── SUBJECT_TEACHER_FK → TEACHER.ID  (faculty of record for this subject)
```

| Table / entity   | Role |
|------------------|------|
| `CLASS_INFO`     | Class/section under a department; holds `DEPARTMENT_FK`, `INSTITUTION_FK`. |
| `SUBJECT`        | One row per subject offering for that class; unique `SUBJECT_CODE` globally. |
| `SUBJECT.SUBJECT_TEACHER_FK` | Teacher assigned in **Department → Academics**; must be same institution and **same department as the class** (enforced in `SubjectServiceImpl`). |
| `LECTURE_PLAN`   | Scheduled session: references `CLASS_FK`, `SUBJECT_FK`, `ASSIGNED_TEACHER_FK`. UI defaults assignee to the subject teacher when present. |

## API (UI)

- **Subjects:** `POST /subject/create`, `PUT /subject/update/{id}` with `subjectTeacherId` (recommended required in UI).
- **Teachers in department:** `POST /teacher/search` with `{ institutionId, departmentId }`.
- **Lecture plans:** `POST /lecture-plan/create` with `assignedTeacherId` aligned to subject teacher when possible.
