# ICTD IMS

**A Java-Based Information Management System for Improving ICTD Office Service Operations**

## 1. Requirements

| Item | Requirement |
|---|---|
| Java | JDK 17 or later (developed on JDK 17.0.20.1) |
| Operating system | Windows 10 or later (developed on Windows 10 Pro). Any system with a desktop and Java should work. |
| Editor (optional) | Visual Studio Code with the **Extension Pack for Java** |
| Libraries | None. The program uses only the Java standard library (Swing, `java.nio`, `java.security`). |
| Database | None. Data is saved in text files. |

Check your Java installation in a terminal:

```bash
java -version
javac -version
```

Both commands must print a version number (17 or higher). If `javac` is not found, install a **JDK**, not only a JRE.

## 2. Project structure

```
ICTD-IMS/
├── src/
│   ├── backend/
│   │   ├── auth/            AccountStorage, HashTable, LoginLogic
│   │   ├── models/          LogRecord, LogType
│   │   └── storage/         AttendanceStorage, FileText, LogStorage
│   └── frontend/
│       ├── auth/            LoginPage            <-- program entry point
│       ├── components/      Formdialog
│       ├── dashboards/      AdminDashboard, OfficeHeadDashboard, READSDashboard,
│       │                    SecretaryDashboard, TechnicianDashboard
│       └── panels/          AttendancePanel, LogPanel, RoleDashboard
└── data/                    created automatically when the program runs
```

| Package | Purpose |
|---|---|
| `backend.auth` | Accounts, login logic, password hashing, and the custom `HashTable<V>` |
| `backend.models` | `LogType` (the six log types and their fields) and `LogRecord` |
| `backend.storage` | Saving and loading logs and attendance; `FileText` escapes special characters |
| `frontend.*` | Swing screens only; they call the backend classes |

## 3. Set up and run

The program starts from the `main` method of **`frontend.auth.LoginPage`**.

### Option A: Visual Studio Code

1. Install a JDK (17 or later) and Visual Studio Code.
2. In VS Code, install the **Extension Pack for Java**.
3. Choose **File > Open Folder** and open the project folder (the one that contains `src`).
4. Open `src/frontend/auth/LoginPage.java`.
5. Click **Run** above the `main` method (or press `F5`).
6. The login window opens.

### Option B: Command line

Run these commands from the project folder (the one that contains `src`).

**Windows (Command Prompt or PowerShell)**

```powershell
javac -d out -sourcepath src src\frontend\auth\LoginPage.java
java -cp out frontend.auth.LoginPage
```

**macOS or Linux**

```bash
javac -d out -sourcepath src src/frontend/auth/LoginPage.java
java -cp out frontend.auth.LoginPage
```

> **Important:** The program saves its files in a `data` folder inside the folder **from which you start it** (the working directory). Always start it from the same folder, or you will see different records.

## 4. First use

### Step 1: Log in as the default administrator

The Administrator account is built into the program and is not stored in a file.

| Field | Value |
|---|---|
| Username | `admin` |
| Password | Set in `src/backend/auth/LoginLogic.java` (constant `ADMIN_PASSWORD`) |

This default account is for demonstration only. Change the password in `LoginLogic.java` before any real use.

### Step 2: Create user accounts

1. In the Administrator dashboard, open **Create Account**.
2. Enter the full name, username, role, password, and confirm the password.
3. Click **Create Account**.

Rules for accounts:

- The full name and username are required.
- The username cannot contain spaces or the `|` symbol, and `admin` is reserved.
- The username is not case-sensitive (`Ana` and `ana` are the same).
- The password must have at least 6 characters.
- Available roles: **Secretary**, **Technician**, **READS Scholar**, and **Office Head** (the Department Head role).

Use **Manage Accounts** to reset a password or delete an account.

### Step 3: Log in as a READS Scholar

Log out, then log in with a READS Scholar account. This is the dashboard where the system's records are fully working.

| Menu item | What it does |
|---|---|
| Home | Shows equipment status counts from the borrow log (Borrowed, Returned, Due, Overdue) |
| Incoming Equipment, Outgoing Equipment | Equipment movement logs |
| Incoming Communication, Outgoing Communication | Communication logs |
| Borrow Equipment | Borrowed equipment with a due date; the Done button becomes **Mark Returned** |
| Request Equipment | Equipment request log |
| READS Attendance | **Time In** and **Time Out** for the signed-in scholar, with attendance history |

On a log page, use **Add**, **Edit**, **Delete**, and **Done**. Dates must be written as `yyyy-MM-dd` (for example, `2026-10-13`). Click a column header to sort the table.

## 5. What is and is not implemented

| Role | Status |
|---|---|
| Administrator | Working: create, list, reset password, delete accounts |
| READS Scholar | Working: six logs and own attendance |
| Department Head (Office Head), Secretary, Technician | **Interface screens only.** Their buttons are not yet connected to storage, and Delete on these screens removes only a row from the table on screen. |

Not implemented: record search, report generation, maintenance records, prioritized service requests, the custom `DynamicArray`, `MaintenanceLinkedList`, `ServiceRequestQueue`, binary search, and insertion sort.

## 6. Data files

The `data` folder and its files are created automatically at startup if they are missing.

| File | Content | Line format |
|---|---|---|
| `data/accounts.txt` | User accounts | `fullName\|username\|role\|salt\|passwordHash` |
| `data/attendance.txt` | READS attendance | `username\|spn\|firstName\|lastName\|date\|morningIn\|morningOut` |
| `data/logs_incoming_equipment.txt` | Incoming equipment | `id\|status\|field1\|field2\|...` |
| `data/logs_outgoing_equipment.txt` | Outgoing equipment | same |
| `data/logs_incoming_communication.txt` | Incoming communication | same |
| `data/logs_outgoing_communication.txt` | Outgoing communication | same |
| `data/logs_borrow_equipment.txt` | Borrowed equipment | same |
| `data/logs_equipment_request.txt` | Equipment requests | same |

Notes:

- Values are separated by `|`. A line that starts with `#` is a comment.
- Dates use `yyyy-MM-dd`; times use `hh:mm a` (for example, `08:05 AM`).
- Passwords are never stored as plain text. Each account has a random salt and a SHA-256 hash.
- **Do not edit the files while the program is running.** Damaged lines are skipped when the program loads, without a warning.
- **Back up** the `data` folder to keep your records. To start over, close the program and delete the `data` folder (this erases all records).

## 7. Important limits

- **One copy at a time.** The program has no file locking and rewrites a whole file at every change. Two copies running on the same `data` folder can overwrite each other's changes. Do not put the `data` folder on a shared drive.
- **Each installation has its own records.** A record added on one computer does not appear on another.
- **Role checks depend on the dashboard.** The storage classes do not check the user's role.
- **Passwords** use a single salted SHA-256 hash, which is weaker than PBKDF2, bcrypt, scrypt, or Argon2id.
- **Personal data.** The files contain names and attendance. Protect the folder with operating-system permissions, and use made-up data for demonstrations.

## 8. Optional: run the backend tests and timing test

`BackendTests.java` and `Bench.java` test the backend classes without the screens.

1. Put both files in the project folder, next to `src`.
2. Compile them:

```bash
javac -d out -sourcepath src BackendTests.java Bench.java
```

3. Create an **empty** folder and run the tests from inside it, so your real `data` folder is not used:

```bash
mkdir testrun
cd testrun
java -cp ../out BackendTests
java -cp ../out Bench
```

`BackendTests` prints `PASS` or `FAIL` for each check and a total at the end. `Bench` prints the median, smallest, and largest time in milliseconds for the hash table, sorting, saving, and loading at several sizes.

## 9. Troubleshooting

| Problem | What to do |
|---|---|
| `'javac' is not recognized` | Install a JDK and add its `bin` folder to the PATH, then open a new terminal. |
| `Could not find or load main class` | Run from the project folder, check the `-cp out` path, and use the class name `frontend.auth.LoginPage`. |
| "The account file could not be read" | Check that the `data` folder can be read and written, and that `accounts.txt` is not open in another program. |
| Records disappeared | You may have started the program from a different folder, so it used a different `data` folder. |
| "The entry could not be saved" | The data file is read-only or locked. Remove the read-only mark and try again. The screen keeps the previous state. |
| Window does not open (Linux) | Swing needs a desktop session; it cannot run on a headless server. |
| Invalid username or password | Usernames are not case-sensitive, but passwords are. Check the role and account in **Manage Accounts**. |

## 10. Technical summary

- **Hash table:** 16 starting buckets, separate chaining, load factor 0.75, doubles and rehashes when exceeded (first resize at the 13th entry).
- **Keys:** lowercase username (accounts); entry id (logs); username plus date (attendance, one record per scholar per day).
- **Sorting:** Java's `List.sort` (a library method, not a custom algorithm).
- **Saving:** every change updates the hash table, then rewrites the file. If saving fails, the change is undone.
- **Passwords:** random 16-byte salt and SHA-256, compared with `MessageDigest.isEqual`.
