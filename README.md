# Pantry – Home Pantry and Shopping Assistant

Android app that tracks the items you have at home, reminds you what to rebuy, and warns you before food expires.

**Team:** Elio Ibrahim · Brian Hakme  
**Course:** Android Development – Final Project

---

## 1. Project idea and intended users

Households often forget what they already have, what is running low, and what is about to expire. They buy things twice or throw food away.

Pantry is for **people who want to track their household items and avoid buying products they already have**. You keep a list of what is at home. When an item runs low, it goes to the shopping list automatically. The app also reminds you, even when it is closed, about items to rebuy and items that expire soon.

## 2. Team members and contribution summary

| Member | Contribution |
|---|---|
| **Brian Hakme** | Edit an item (shared Add/Edit form, `edit` route, update with the same id) · Search by name · Filter by category (chips) · Fix of the low-stock rule (SQL `CASE` in the DAO) |
| **Elio Ibrahim** | Expiration dates (DatePicker, "Expires in X days" labels, "Expiring first" sort) · Room v1 → v2 migration · WorkManager background check · Notifications (channel, permission, low-stock and expiring-soon reminders) |
| **Both** | Midterm base: add items, change quantity, low stock, shopping list, Room storage, navigation · Architecture (MVVM) · Testing on a real device · Presentation |

## 3. Main features

**Midterm (base)**
- Add pantry items with a name, category, quantity and low-stock threshold (with validation)
- Change the quantity with − / + buttons
- Items at or below their threshold are marked **low stock** and appear in the **shopping list**
- Mark an item as bought from the shopping list, or delete an item
- All data is saved locally and stays after the app is closed

**Final**
- **Edit an item:** tap its name to open the form, already filled in
- **Search:** find items by name
- **Filter:** show only one category with chips; works together with search
- **Expiration dates:** optional date per item, labels such as "Expires tomorrow" (red when 2 days or fewer are left), and an "Expiring first" sort
- **Room migration:** the database moved to version 2 without losing existing items
- **Background reminders:** a WorkManager task runs at app start and every 12 hours, and sends notifications for items to rebuy and items expiring within 3 days

## 4. Technologies and Android concepts

| Concept | Where it is used |
|---|---|
| **Kotlin** | Whole project (data classes, nullable types, coroutines) |
| **Jetpack Compose + Material 3** | All screens; `LazyColumn`, `LazyRow`, `FilterChip`, `DatePicker`, `OutlinedTextField` |
| **Navigation Compose** | `AppNavHost`: routes `pantry`, `add`, `edit`, `shopping` |
| **MVVM: ViewModel + StateFlow** | `PantryViewModel`, `ShoppingViewModel`, `ItemsUiState` (Loading / Content / Error), `stateIn` |
| **Repository** | `PantryRepository`: holds the low-stock and expiry rules, shared by the ViewModels and the worker |
| **Coroutines** | `suspend` DAO functions, `viewModelScope.launch`, `CoroutineWorker` |
| **Room** | Entity, DAO, Database (version 2) with `MIGRATION_1_2` |
| **Saved UI state** | `rememberSaveable` for search, filter, sort and form fields (kept on rotation) |
| **WorkManager** | `LowStockWorker`: one-time at start + periodic every 12 h, battery-not-low constraint |
| **Notifications + permissions** | Notification channel (Android 8+), `POST_NOTIFICATIONS` runtime permission (Android 13+) |

**Architecture**

    Screen → ViewModel → Repository → DAO → Room
       ↑                                       |
       └───── StateFlow ← Flow (new data) ←─────┘

Events travel from the screen to the database. New data comes back through a Flow, so the screen updates automatically.

**Example end to end:** tap + → fill in the form → `PantryViewModel.addItem()` → `PantryRepository.save()` → `PantryDao.upsert()` → Room → the new item appears in the list.

**Project structure**

    data/      Room entity, DAO, database (+ migration), repository, expiry helpers
    screens/   Compose screens, ViewModels, UI state and navigation
    worker/    LowStockWorker (WorkManager)
    ui/theme/  Material 3 theme
    PantryApplication.kt   Creates the repository, the notification channel and schedules the worker
    MainActivity.kt        Asks for the notification permission and sets the Compose content

## 5. Setup and run

**Requirements**
- Android Studio (latest stable version)
- Android SDK Platform API 37 (install it from Tools → SDK Manager if Android Studio asks)
- An Android phone or emulator running Android 8.0 (API 26) or newer

**Run from source**
1. Clone the repository: `git clone https://github.com/elioibr/Pantry.git`
2. Open the `Pantry` folder in Android Studio (File → Open).
3. Wait for the Gradle sync to finish.
4. Connect a phone with USB debugging enabled, or start an emulator.
5. Click Run ▶. On Android 13+, allow notifications when asked.



**Demo video:** _add the link here_

**Quick test**
1. Tap + and add *Milk*, category *Dairy*, quantity 2, low at 1. Tap − once: Milk is low stock and appears in the shopping list (cart icon).
2. Search "milk", then tap the *Dairy* chip.
3. Tap *Milk* to edit it and change the quantity.
4. Add *Yogurt* with an expiration date tomorrow: the label is red. Turn on "Expiring first".
5. Close the app completely and open it again: notifications for items to rebuy and items expiring soon appear.

## 6. Known limitations and future improvements

**Limitations**
- Data is stored only on the phone: no account, cloud backup or sharing between devices or household members.
- Reminders depend on Android scheduling: the 12-hour check can be delayed by battery saving (Doze), and no notification is shown if the permission is refused.
- Search and filter run on the list in memory, which is fine for a household pantry but not for very large lists.
- No automated tests yet.

**Future improvements**
- Unit tests for the DAO, repository and ViewModels, and UI tests for the main screens
- Let the user choose the reminder time and the number of days before expiry
- Undo after deleting an item
- Optional cloud backup and sharing with other household members
- Barcode scanning to add items faster (left out on purpose, as the project brief excludes it from the MVP)
