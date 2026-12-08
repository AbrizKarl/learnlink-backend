# LearnLink Android API notes

The backend listens on port `8080`. Use an address reachable from the Android runtime:

- Android Emulator: `http://10.0.2.2:8080`
- Physical device: `http://<computer-LAN-IP>:8080` (both devices must be on the same network)

Do not use `localhost` from an emulator or phone; it refers to that device. For a real deployment, use HTTPS and a configured DNS name.

## Login and session handling

Authentication uses an HTTP session cookie. Keep the cookie returned by login and send it on later requests. Spring CSRF protection is enabled for state-changing requests:

1. `GET /csrf` to receive the `XSRF-TOKEN` cookie and CSRF token response.
2. Send the cookie and token in the `X-XSRF-TOKEN` header on `POST /auth/api/login` and `POST /auth/api/register`; both are public routes but still protected by CSRF.
3. Retain the session cookie returned by login and send it on later requests.
4. Send the current CSRF token on all later POST, PUT, and DELETE requests.
5. `POST /auth/api/logout` to invalidate the session (also requires CSRF).

For Android WebView/browser clients, configure `APP_CORS_ALLOWED_ORIGINS` as a comma-separated list of exact origins. Native Android HTTP clients are not subject to browser CORS enforcement.

## Account endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| POST | `/auth/api/register` | Register a Student or Teacher | Public; CSRF applies |
| POST | `/auth/api/login` | Authenticate and establish session | Public |
| GET | `/auth/api/me` | Current account summary | Authenticated session |
| POST | `/auth/api/logout` | End current session | Authenticated session; CSRF |

Example login:

```json
{
  "email": "student@example.com",
  "password": "your-password"
}
```

## Class, dashboard, and progress endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| POST | `/class/api/create` | Create a class | Teacher |
| GET | `/class/api/my-classes` | List the signed-in teacher's classes | Teacher |
| POST | `/class/api/{classId}/subjects` | Assign a teacher-owned subject | Owning teacher |
| POST | `/class/api/{classId}/enrollments` | Enroll a student by `studentId` | Owning teacher |
| GET | `/class/api/my-enrollment` | Read the signed-in student's enrollment | Student |
| GET | `/class/api/{classId}/students` | Read a class roster | Owning teacher |
| GET | `/class/api/{classId}/subjects` | Read assigned subjects | Owning teacher |
| GET | `/class/api/{classId}/performance` | Read lesson and graded-quiz statistics | Owning teacher |
| GET | `/student/api/dashboard` | Read own class, lessons, progress, and attempts | Student |
| PUT | `/lesson/api/topics/{topicId}/completion` | Mark an assigned lesson complete | Student |

Class creation example:

```json
{
  "gradeLevel": 6,
  "sectionName": "6-A"
}
```

Enrollment example:

```json
{
  "studentId": 123
}
```

The dashboard returns empty lists and nullable rates when there is no corresponding data. Quiz averages only include attempts with a known, positive `totalQuestions` value and a valid score. Historical attempts without that denominator remain unknown and are not given an estimated percentage.

## Quiz endpoints

| Method | Path | Purpose | Access |
|---|---|---|---|
| GET | `/quiz/api/getAllQuizzes` | List quizzes visible to the account | Student or Teacher |
| POST | `/quiz/api/{quizId}/grade` | Submit answers for server-side grading | Student |
| GET | `/quiz/api/my-attempts` | Read own historical attempts | Student |
| GET | `/quizAttempt/api/getAllQuizAttempts` | Read scoped attempt history | Student or Teacher |
| GET | `/question/api/quiz/{quizId}` | Read student-facing questions | Student |
| GET | `/question/api/quiz/{quizId}/manage` | Read questions including answer keys | Owning Teacher |

Quiz scores are computed by the server; clients cannot create or edit attempts through the legacy generic attempt-write routes.

## Development configuration

Database connection settings can be overridden with `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD`. The checked-in defaults are for local development only and must be replaced with managed secrets in a deployment. `APP_CORS_ALLOWED_ORIGINS` configures exact allowed origins; do not use a permissive wildcard with session credentials.
