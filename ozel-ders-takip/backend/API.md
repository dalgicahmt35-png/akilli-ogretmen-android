# API Contract (v1)

Base path: `/api/v1`. All requests and responses use JSON except file upload/download. Production must use HTTPS.

## Authentication
- `POST /auth/bootstrap`: create the first teacher account. Requires one-time bootstrap secret held only as a server secret; disable after first use.
- `POST /auth/login`: email + password; returns short-lived access token.
- `POST /auth/refresh`: rotate refresh token.
- `POST /auth/logout`: revoke refresh token.
- `GET /me`: current profile and role.

## Teacher-only
- `POST /students`: create student and link to teacher.
- `POST /guardians`: create parent and link to a teacher-owned student.
- `GET /students`: list only teacher-owned students.
- `POST /assignments`: create assignment and recipients.
- `POST /curriculum/outcomes`: add/update curriculum data for the teacher's selected academic year.
- `POST /plans`: create weekly plan linked optionally to a MEB outcome.
- `GET /reports/students/:id`: report for a student owned by the teacher.
- `POST /resources`: add reference material and topic metadata.
- `POST /submissions/:id/review`: teacher feedback and status.

## Student
- `GET /assignments`: only assignments assigned to the authenticated student.
- `POST /assignments/:id/submissions`: submit a file for an assigned task.
- `POST /question-logs`: record target/correct/wrong/blank for own account.
- `GET /plans`: own weekly plan and topic status.
- `GET /resources`: approved resources shared with the student.

## Parent
- `GET /children`: only explicitly linked children.
- `GET /children/:id/summary`: homework, question logs, topic progress and teacher feedback for linked child.
- No parent write access to grades, assignments or curriculum.

## File API
- `POST /files`: authenticated upload; validate extension, MIME type, byte size and ownership. Store private object in R2.
- `GET /files/:id`: authorize the requesting user against assignment/submission/resource relationships before streaming.
- Never expose permanent public object URLs.

## Authorization invariants
- A teacher can only access students in `teacher_students`.
- A student can only read/write their own records and assignments in `assignment_recipients`.
- A parent can only read data for IDs in `guardian_student`.
- Every update/delete query must include ownership constraints, not only a client-supplied ID.
- Validate all counts as nonnegative integers; reject impossible totals and malformed dates.
- Apply per-user rate limits and audit sensitive operations.
- Passwords must be hashed server-side using a modern password KDF; never store plaintext.
- Do not put server secrets in the Android APK.
