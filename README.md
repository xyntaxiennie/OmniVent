# OmniVent: Event Reservation and Management System

A database-driven web application where **customers** browse events and reserve dates/time slots,
and **organizers** manage events, schedules and reservations.

Stack: Java 17+, Spring Boot 3.3 (MVC, Security, Data JPA), Thymeleaf, Bootstrap 5, MariaDB/MySQL (XAMPP + phpMyAdmin).

---

## 1. Requirements

| Tool | Version | Notes |
|------|---------|-------|
| JDK | 17 or newer | `java -version` |
| Maven | 3.9+ | or use the Maven built into IntelliJ IDEA / Eclipse / VS Code |
| XAMPP | any recent | needs Apache (for phpMyAdmin) and MySQL (MariaDB) |
| Internet | | first Maven run downloads dependencies; pages load Bootstrap and fonts from a CDN |

## 2. Database setup (phpMyAdmin)

1. Open the **XAMPP Control Panel** and start **MySQL** and **Apache**.
2. Open <http://localhost/phpmyadmin>.
3. With **no database selected**, click the **Import** tab.
4. Choose `database/omnivent_db.sql` and click **Import**.
5. `omnivent_db` appears in the left panel with 4 tables: `users`, `events`, `event_schedules`, `reservations`.

The script is safe to run again; it never deletes existing data.
To start completely over (deletes everything): run `DROP DATABASE omnivent_db;` in phpMyAdmin, then import again.

## 3. Configure the connection

`src/main/resources/application.properties` already matches XAMPP defaults
(`root`, empty password, port 3306). If your MySQL root user has a password, set `spring.datasource.password`.

## 4. Run

```
mvn spring-boot:run
```

Open <http://localhost:8080>. The console should print:

```
Connected to database 'omnivent_db'.
All required tables found: [users, events, event_schedules, reservations]
Default organizer account created: organizer@omnivent.local
```

(In an IDE: run the `OmniventApplication` class.)

### Default organizer account

| Email | Password |
|-------|----------|
| `organizer@omnivent.local` | `Organizer@123` |

It is created on the first start (the password is stored as a BCrypt hash). Change the credentials in
`application.properties` **before the first run**, or change the password later on the Organizer Profile page.
Customers create their own accounts at `/register`. Registration can never create an organizer.

## 5. Project structure

```
omnivent/
├── database/omnivent_db.sql            Database creation script (import in phpMyAdmin)
├── pom.xml                             Maven build and dependencies
├── uploads/                            Uploaded event images (created automatically)
└── src/main
    ├── java/com/omnivent
    │   ├── OmniventApplication.java    Entry point
    │   ├── config/                     SecurityConfig (URL rules, BCrypt), WebConfig (serves /uploads),
    │   │                               DataInitializer (default organizer), DatabaseConnectionChecker
    │   ├── model/                      JPA entities: User, Event, EventSchedule, Reservation + enums
    │   ├── dto/                        Form objects with validation rules + dashboard/view helpers
    │   ├── repository/                 Spring Data JPA repositories (parameterized queries)
    │   ├── service/                    Business rules: UserService, EventService, ScheduleService,
    │   │                               ReservationService, DashboardService, FileStorageService
    │   ├── security/                   CustomUserDetails, CustomUserDetailsService (login from DB)
    │   ├── exception/                  BusinessRuleException, ResourceNotFoundException, handler
    │   └── controller/
    │       ├── PublicController        Home, About, Browse Events, Event Details
    │       ├── AuthController          Login page, Registration
    │       ├── customer/               Dashboard, Profile, Reservations, reservation flow
    │       └── organizer/              Dashboard, Profile, Events, Schedules, Reservations
    └── resources
        ├── application.properties
        ├── static/css, static/js       Styling and the confirmation-dialog script
        └── templates                   Thymeleaf pages: public/, customer/, organizer/, fragments/, error/
```

### How the layers work together

`Browser -> Controller -> Service -> Repository -> MariaDB`

* **Controllers** only read the request, call a service and pick a page.
* **Services** hold every business rule and ownership check (so rules live on the server, not in JavaScript).
* **Repositories** talk to the database with parameterized queries (no SQL injection).

## 6. Business rules and where they are enforced

| Rule | Enforced in |
|------|-------------|
| Only customers reach `/customer/**`, only organizers reach `/organizer/**` | `SecurityConfig` |
| Customers see and cancel only their own reservations | `ReservationService.getForCustomer / cancelByCustomer` |
| Organizers manage only their own events, schedules, reservations | `EventService.getOwned`, `ScheduleService.getOwnedSchedule`, `ReservationService.assertOrganizerOwns` |
| Only published events with upcoming, available slots can be reserved | `ReservationService.create` |
| One active (pending/confirmed) reservation per slot | row lock in `ReservationService` **and** UNIQUE key on `reservations.active_schedule_id` |
| Cancelled/rejected reservations free the slot | `ReservationService.applyTransition` + generated column (NULL when not active) |
| Slot availability updates on confirm/cancel/reject | `ReservationService.applyTransition` |
| Overlapping slots of one event are rejected | `ScheduleService.ensureNoOverlap` |
| Passwords hashed with BCrypt | `UserService`, `SecurityConfig` |
| Duplicate emails blocked | `UserService` + UNIQUE key `uq_users_email` |
| All forms validated on the server | Bean Validation annotations in `dto/` + services |
| Image uploads: JPG/PNG/GIF/WebP only, max 5 MB, type checked from file bytes | `FileStorageService` |
| CSRF protection on every POST form | Spring Security + `th:action` |

Reservation status life cycle:

```
PENDING   -> CONFIRMED | REJECTED | CANCELLED
CONFIRMED -> CANCELLED
CANCELLED and REJECTED are final
```

## 7. Pages

| Page | URL | Who |
|------|-----|-----|
| Home, About | `/`, `/about` | everyone |
| Browse Events, Event Details | `/events`, `/events/{id}` | everyone |
| Registration, Login | `/register`, `/login` | everyone |
| Customer Dashboard | `/customer/dashboard` | customer |
| Make a Reservation (choose, review, submit) | `/customer/events/{id}/reserve` | customer |
| My Reservations, Reservation Details | `/customer/reservations`, `/customer/reservations/{id}` | customer |
| Customer Profile | `/customer/profile` | customer |
| Organizer Dashboard | `/organizer/dashboard` | organizer |
| Manage Events, Add Event, Edit Event | `/organizer/events`, `/organizer/events/new`, `/organizer/events/{id}/edit` | organizer |
| Manage Schedules | `/organizer/events/{id}/schedules` | organizer |
| Manage Reservations, Reservation Details | `/organizer/reservations`, `/organizer/reservations/{id}` | organizer |
| Organizer Profile | `/organizer/profile` | organizer |

## 8. Troubleshooting

| Problem | Fix |
|---------|-----|
| `Communications link failure` / cannot connect | MySQL is not running in XAMPP, or the port is not 3306. |
| `Unknown database 'omnivent_db'` | Import `database/omnivent_db.sql` (section 2). |
| `Access denied for user 'root'` | Set `spring.datasource.password` in `application.properties`. |
| `Port 8080 was already in use` | Change `server.port` in `application.properties`. |
| Console says `Missing tables` | The import did not finish. Re-import the SQL file. |
| Cannot log in as organizer | The account is created on startup. Check the console for `Default organizer account`. |
| Pages look unstyled | The browser needs internet access for the Bootstrap/Google Fonts CDN. |
| Images do not show after restart | Keep the `uploads/` folder next to `pom.xml` and run from the project folder. |

See **TESTING.md** for the step-by-step verification checklist.
