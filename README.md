# Job Application Tracker

Assessment project #14 — a small full-stack app for tracking job applications against companies.

- **Backend** — Spring Boot 3 / Java 17 / MySQL 8 / Flyway
- **Frontend** — React 18 / TypeScript / Vite / Tailwind CSS

## Domain

| Entity | Fields |
| --- | --- |
| **Company** (parent) | `name`, `role`, `location` |
| **Application** (child) | `status`, `appliedDate`, `notes`, `company` reference |

Applications move through a fixed pipeline: **Applied → Interview → Offer / Rejected**.
The server is the sole authority on that pipeline; invalid moves are rejected with `409 Conflict`.

Full setup, API reference and design notes are added as the project is built.
