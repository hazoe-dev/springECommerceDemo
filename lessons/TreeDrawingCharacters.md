# 📂 Tree Drawing Characters Cheat Sheet

| Character | Name / Meaning                           | Example Usage       |
| --------- | ---------------------------------------- | ------------------- |
| `├`       | Branch with more children below          | `├── folder`        |
| `└`       | Last branch in a folder                  | `└── file.txt`      |
| `│`       | Vertical line connecting branches        | `│   ├── file.java` |
| `─`       | Horizontal line connecting branch        | `├── file.txt`      |
| `┬`       | Branch with children above (less common) | `┬── folder`        |
| `┐`       | Top-right corner (less common)           | `┌── folder`        |
| `┌`       | Top-left corner (less common)            | `┌── folder`        |
| `┘`       | Bottom-right corner (less common)        | `└── file.txt`      |
| `└`       | Bottom-left corner / last item           | `└── file.txt`      |

---

### ✅ Example Tree Structure in Markdown/README

```text
com.yourname.audiostreaming
├── auth
│   ├── AuthController.java
│   ├── AuthService.java
│   └── JwtProvider.java
├── audio
│   ├── AudioController.java
│   ├── AudioService.java
│   └── StreamingService.java
├── library
│   ├── LibraryController.java
│   └── LibraryService.java
├── progress
│   ├── ProgressController.java
│   └── ProgressService.java
├── search
│   └── SearchService.java
├── common
│   ├── exception
│   ├── security
│   └── response
└── config
    └── AppConfig.java
```

**💡 Notes:**

* These characters are purely for **visual representation** in text/Markdown.
* You **don’t create these as files/folders** in the project.
* Copy-paste works on **VSCode, GitHub README, Markdown editors**.
* Use `│` + spaces to align nested items neatly.

