# Restaurant Inventory System (CN4001, Milestone 2)

Group 20: Marwan Ismail Mahmoud (26103076), Youssef Essam Elsayed (26104844),
Fady George Shawky Samoel (24101838), Moazz El Masry (25101399)

A Java console app that helps a small restaurant (pizzeria) keep its stock accurate.
Every use of stock updates the number immediately, saves it, and warns when an item is below its minimum.

## Run

```
javac *.java
java Main
```

Needs Java 11 or newer. On the first run the program asks you to create the manager account.
Data is saved in a `data/` folder next to the program (not uploaded to GitHub, see `.gitignore`).

## Users and roles

| Role | Menu |
|------|------|
| Manager | Add item, receive delivery, use stock, view stock (with prices), low-stock alerts, add dish recipe, dish cost, manage users |
| Kitchen staff | Use stock, view stock (no prices), low-stock alerts |

## Security

- Passwords are hashed with PBKDF2 (HmacSHA256, 120,000 rounds) and a random salt per user. No plain text is stored.
- Password rules: 8-64 characters, uppercase, lowercase, digit, must not contain the username.
- Lockout: 3 wrong passwords lock the account for 5 minutes. The lock is saved, so restarting does not reset it. A manager can unlock it.
- The program closes after 5 failed attempts in one session.
- Safe errors: login always says "Invalid username or password."; unexpected errors show a generic message with no technical details.
- Role checks: staff get a separate menu and never see prices or user management.
- All input is validated: names use a safe pattern (no `|` `,` `:` that could break the data files), numbers must be plain and in range, stock can never go below 0.
- `data/` is in `.gitignore` so password hashes are never pushed to GitHub.

## Course topics

| Topic | Where |
|-------|-------|
| Variables and data types | `Item`, `User` fields (String, double, int, long, byte[]) |
| Scanner input | `readLine`, `readInt`, `readNumber` in `Main` |
| Input validation | `readName`, `readUnit`, `readUsername`, `readNumber`, `Security.passwordProblem` |
| if/else and switch | Login checks; `managerChoice`, `staffChoice`, `manageUsers` |
| Loops | Menu loop, input retry loops, stock listing, login attempts |
| Methods | One method per feature in `Main` |
| Recursion | `cost()` in `Main`: dish cost through sub-dishes down to ingredients |
| Secure login | `login()` and `Security` |
| Safe error messages | `LOGIN_ERROR` and the catch block in `main` |

## Known limits (next phase)

- Staff record what they use by hand. Linking stock to cashier orders is a future step.
- One computer only. Several devices would need a shared database.
- No automatic log-out after inactivity.
