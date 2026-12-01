# Hostel Maintenance & Auto-Escalation Portal

A Java desktop mini project. Students report hostel problems, the warden assigns
workers, and complaints that cross their time limit are escalated automatically.

## Requirements
JDK 11 or later. No external library or database is needed.

## How to run
- Windows: double-click `run.bat`
- Linux / macOS: `sh run.sh`
- Eclipse / IntelliJ: create a Java project, copy the `hostel` folder into `src`,
  and run `hostel.Main`

## Sample logins (password for all: 1234)
| Username | Role |
|---|---|
| student1, student2 | Student |
| electrician, plumber | Worker |
| warden | Warden |
| chief | Chief Warden |

## Demo steps for viva
1. Login as `student1`, raise an ELECTRICAL complaint with HIGH priority, logout.
2. Login as `warden`, click **Demo: Skip 24h**. The row turns yellow (Level 1).
3. Click **Demo: Skip 24h** again. The row turns red (Level 2, Chief Warden).
4. Select the row and **Assign Worker**, logout.
5. Login as `electrician`, **Start Work**, then **Mark Resolved**, logout.
6. Login as `student1`, **Confirm Solved** (or **Reopen**).
7. Use **View Details** to show the complete history.

To start again with empty data, close the app and delete the `data` folder.

## Rules
| Priority | Level 1 (Warden) after | Level 2 (Chief Warden) after |
|---|---|---|
| HIGH | 24 hours | 48 hours |
| MEDIUM | 48 hours | 96 hours |
| LOW | 72 hours | 144 hours |

- Status flow: OPEN -> ASSIGNED -> IN_PROGRESS -> RESOLVED -> CLOSED
- A reopened complaint gets a new time limit and keeps its old escalation level.
- One room cannot have two pending complaints of the same category.
- Escalation is an on-screen alert (colour, level and history). No SMS or email is sent.
- The app checks deadlines at start, at login and every 30 seconds on the dashboard.

## Project structure
| Package / class | Purpose |
|---|---|
| `hostel.Main` | Starts the application |
| `hostel.model` | User, Complaint and enums |
| `hostel.data.DataStore` | Saves and loads data in `data/hostel.dat` |
| `hostel.service.HostelService` | Rules, permissions, escalation, reports |
| `hostel.ui` | Swing screens |

## Java concepts used
- OOP: classes, encapsulation, inheritance (`JFrame`, `HostelException`)
- Enums with fields (`Priority`)
- Collections: `ArrayList`, `LinkedHashMap`, `Comparator`
- Custom exception handling
- File handling and serialization
- Date and time API (`LocalDateTime`)
- Swing GUI, event handling with lambdas, `javax.swing.Timer`
- SHA-256 password hashing

## Limitations and future scope
- Runs on one computer. Future: MySQL with JDBC, or a web version.
- Sample passwords are for demonstration, and users cannot change them yet.
- Hashing is simple; a real system should use a slow salted hash such as PBKDF2.
- Future: email alerts, photo upload, worker ratings.
