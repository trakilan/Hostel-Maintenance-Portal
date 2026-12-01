<div align="center">

# 🏠 Hostel Maintenance & Auto-Escalation Portal

**No more forgotten complaints. If a problem is not fixed in time, it moves up automatically.**

![Java](https://img.shields.io/badge/Java-11%2B-orange)
![GUI](https://img.shields.io/badge/GUI-Swing-blue)
![Database](https://img.shields.io/badge/Database-Not%20required-brightgreen)

</div>

## ✨ Features

- 📝 Students raise, track, confirm or reopen complaints
- 👷 Wardens assign workers, and workers update progress
- ⏰ Overdue complaints are **escalated automatically**
- 📊 Reports, CSV export and full complaint history
- 🔐 Role-based login with hashed passwords

## 📸 Screenshots

### Warden Dashboard
![Warden dashboard with escalated complaints](warden-dashboard.png)

### Student Dashboard
![Student dashboard](student-dashboard.png)

| Report | Complaint History |
|:---:|:---:|
| ![Report window](report.png) | ![Complaint history window](history.png) |

<div align="center">
<img src="login.png" alt="Login screen" width="420">
</div>

### Warden Dashboard
![Warden dashboard with escalated complaints](screenshots/warden-dashboard.png)

### Student Dashboard
![Student dashboard](screenshots/student-dashboard.png)

| Report | Complaint History |
|:---:|:---:|
| ![Report window](screenshots/report.png) | ![Complaint history window](screenshots/history.png) |

<div align="center">
<img src="screenshots/login.png" alt="Login screen" width="420">
</div>

## 🔄 How It Works

```mermaid
flowchart LR
    A[Open] --> B[Assigned] --> C[In Progress] --> D[Resolved] --> E[Closed]
    D -- Reopen --> A
```

| Priority | 🟡 Warden alert | 🔴 Chief Warden alert |
|---|---|---|
| High | after 24 h | after 48 h |
| Medium | after 48 h | after 96 h |
| Low | after 72 h | after 144 h |

## 🚀 Run It

You need **JDK 11 or later**.

```bash
git clone https://github.com/trakilan/Hostel-Maintenance-Portal.git
cd Hostel-Maintenance-Portal
```

- **Windows:** double-click `run.bat`
- **Linux / macOS:** `sh run.sh`

## 🔑 Demo Logins

Password for all: `1234`

| Student | Worker | Warden | Chief Warden |
|---|---|---|---|
| `student1`, `student2` | `electrician`, `plumber` | `warden` | `chief` |

💡 **Quick demo:** raise a High priority complaint, log in as `warden`, and click **Demo: Skip 24h** twice.

## 🛠️ Built With

Java · Swing · OOP · Collections · Serialization · `LocalDateTime` · SHA-256

```
src/hostel
├── model     # User, Complaint, enums
├── data      # saving and loading
├── service   # rules and escalation
└── ui        # screens
```

## 🔮 Future Scope

MySQL database · Web version · Email alerts · Photo upload

> **Note:** This is a mini project that runs on one computer. Alerts appear inside the app only.
