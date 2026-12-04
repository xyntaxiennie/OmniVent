# OmniVent test procedures

Run these after the first start. Use two browsers (or one normal window and one private window) so you can be
logged in as an organizer and a customer at the same time. Expected results are in **bold**.

Test accounts: organizer `organizer@omnivent.local` / `Organizer@123`. Create customers through `/register`.

## 1. Registration and login
| # | Steps | Expected |
|---|-------|----------|
| 1.1 | `/register`, submit an empty form | **Required-field errors under each field** |
| 1.2 | Password `abc` | **Password rule error** |
| 1.3 | Password and Confirm differ | **"Passwords do not match."** |
| 1.4 | Register `alice@test.com` with valid data | **Redirect to Login with "Account created"** |
| 1.5 | Register `alice@test.com` again (also try `ALICE@test.com`) | **"That email is already registered."** |
| 1.6 | phpMyAdmin: open `users` | **Password column is a `$2a$...` BCrypt hash, role CUSTOMER** |
| 1.7 | Log in with a wrong password | **"Invalid email or password."** |
| 1.8 | Log in as Alice | **Customer dashboard with "Welcome back, Alice"** |
| 1.9 | Log out | **Back to Login with "You have been logged out."; `/customer/dashboard` now redirects to Login** |

## 2. Role protection
| # | Steps | Expected |
|---|-------|----------|
| 2.1 | Logged in as customer, open `/organizer/dashboard` | **403 Access denied page** |
| 2.2 | Logged in as organizer, open `/customer/dashboard` and `/customer/reservations` | **403 Access denied page** |
| 2.3 | Logged out, open `/customer/reservations` or `/organizer/events` | **Redirect to Login** |
| 2.4 | Logged in as organizer, open a published event's details page | **Slots shown, no Reserve buttons, notice that only customers can reserve** |

## 3. Event management (organizer)
| # | Steps | Expected |
|---|-------|----------|
| 3.1 | Organizer dashboard on a fresh database | **All counters 0** |
| 3.2 | Events -> Add event: leave fields empty | **Validation errors** |
| 3.3 | Add event "Photography Workshop", category Workshop, location, description, status **Published**, upload a JPG | **Event created; you land on its Schedules page** |
| 3.4 | Try uploading a `.txt` file renamed to `.jpg` | **"Upload a JPG, PNG, GIF or WebP image."** |
| 3.5 | Add a second event with status **Unpublished** | **Appears in the organizer list as Unpublished** |
| 3.6 | Edit the event: change the location, replace the image | **Saved; new image shown** |
| 3.7 | Click Unpublish, then Publish | **Status badge changes each time** |

## 4. Schedule management
| # | Steps | Expected |
|---|-------|----------|
| 4.1 | On Schedules, add a slot for a date 7 days from now, 09:00 to 11:00 | **Slot appears as Available** |
| 4.2 | Add a slot in the past | **"The schedule must start in the future."** |
| 4.3 | Add a slot with end time before start time | **"The end time must be later than the start time."** |
| 4.4 | Add 10:00 to 12:00 on the same date | **"That time overlaps another slot..."** |
| 4.5 | Add 11:00 to 13:00 on the same date (touching, not overlapping) | **Accepted** |
| 4.6 | Edit a free slot's time | **Saved** |
| 4.7 | Remove a free slot (confirm dialog) | **Dialog appears; slot removed after confirming** |

## 5. Browsing (public)
| # | Steps | Expected |
|---|-------|----------|
| 5.1 | Logged out, open `/events` | **Only Published events shown, with image, category, location, open-slot count** |
| 5.2 | Search for part of an event name; filter by category | **Results narrow correctly; Clear filters works** |
| 5.3 | Open an Unpublished event's URL directly (`/events/{id}`) | **404 page** |
| 5.4 | Open a published event | **Description, and dates/times with Available or Booked** |
| 5.5 | Click "Log in to reserve" | **Login page** |

## 6. Reservations (customer)
| # | Steps | Expected |
|---|-------|----------|
| 6.1 | As Alice, on event details click Reserve on a slot | **Step 1 page with the slot pre-selected** |
| 6.2 | Press Review without choosing a slot (open `/customer/events/{id}/reserve` directly) | **"Choose a date and time slot."** |
| 6.3 | Choose a slot, add remarks, Review | **Review page with event, date, time, your details, remarks. Nothing saved yet (check `reservations` table)** |
| 6.4 | Click Change | **Back to step 1 with your choices kept** |
| 6.5 | Submit reservation | **Redirect to Reservation Details, success message, status Pending; row in `reservations`; slot is `BOOKED` in `event_schedules`** |
| 6.6 | Customer dashboard | **Total 1, Pending 1** |
| 6.7 | Event details page (as anyone) | **That slot now shows Booked** |
| 6.8 | Register a second customer Bob, try to reserve the same slot (use Alice's `scheduleId` from the URL) | **"Sorry, that time slot was just taken..."** |
| 6.9 | Bob opens `/customer/reservations/{Alice's id}` | **403 Access denied** |
| 6.10 | Bob POSTs a cancel for Alice's reservation (e.g. edit the form's URL) | **403 Access denied** |

## 7. Organizer reservation handling
| # | Steps | Expected |
|---|-------|----------|
| 7.1 | Organizer dashboard | **Reservations 1, Pending 1** |
| 7.2 | Manage reservations: search "alice", then filter status Pending | **Alice's reservation listed; other searches return "No reservations match."** |
| 7.3 | Open Details | **Customer name, email, contact number, remarks, buttons Confirm / Reject / Cancel** |
| 7.4 | Click Confirm | **Status Confirmed. Alice sees Confirmed on her dashboard and in My reservations** |
| 7.5 | On Schedules, look at the slot | **Booked, shows Alice's name, Edit/Remove replaced by "Locked while reserved"** |
| 7.6 | Try to remove or edit that slot by URL | **Error: "This slot is reserved..."** |
| 7.7 | Click Cancel (confirm dialog) on the confirmed reservation | **Status Cancelled; slot is Available again** |
| 7.8 | Bob now reserves the freed slot; organizer clicks Reject | **Status Rejected; slot is Available again** |
| 7.9 | Open a Cancelled or Rejected reservation | **No action buttons; message that it can no longer be changed** |

## 8. Customer cancellation
| # | Steps | Expected |
|---|-------|----------|
| 8.1 | Alice reserves another slot, then clicks Cancel (confirm dialog) | **Cancelled; slot Available again; organizer sees Cancelled** |
| 8.2 | Reserve a slot, confirm it as organizer, cancel as customer | **Allowed; slot freed** |

## 9. Event deletion and archiving
| # | Steps | Expected |
|---|-------|----------|
| 9.1 | Delete an event that has no reservations (confirm dialog) | **Event and its slots removed; image file removed from `uploads/`** |
| 9.2 | Delete an event that has reservations | **Archived instead (info message); customers still see their history; event hidden from Browse** |

## 10. Profiles
| # | Steps | Expected |
|---|-------|----------|
| 10.1 | Customer Profile: change name and contact number | **Saved; dashboard greeting shows the new name** |
| 10.2 | Change password with a wrong current password | **"Your current password is incorrect."** |
| 10.3 | Change password correctly, log out, log in with the new one | **Works** |
| 10.4 | Same checks on Organizer Profile | **Same behavior** |

## 11. Double-booking under load (optional)
Open the same event's Reserve step in two browsers (two different customers), choose the same slot in both,
and press Submit in both within a second or two. **Exactly one succeeds; the other sees "Sorry, that time slot was just taken."**
In phpMyAdmin run `SELECT schedule_id, COUNT(*) FROM reservations WHERE reservation_status IN ('PENDING','CONFIRMED') GROUP BY schedule_id;`
**No count is ever greater than 1.**

## 12. Security spot checks
* View page source on any form: **a hidden `_csrf` field is present on every POST form.**
* Search box: enter `' OR 1=1 --` **-> simply "No events found"; no error.**
* Event name `<script>alert(1)</script>` **-> displayed as plain text, never executed.**
