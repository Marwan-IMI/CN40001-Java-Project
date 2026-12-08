import java.io.Console;
import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.regex.Pattern;

/** Restaurant Inventory System - console app with secure login and role-based menus. */
public class Main {
    private static final Scanner sc = new Scanner(System.in);

    private static final int MAX_ACCOUNT_FAILS = 3;     // wrong passwords before an account locks
    private static final int MAX_SESSION_FAILS = 5;     // wrong attempts before the program closes
    private static final long LOCK_MINUTES = 5;
    private static final String LOGIN_ERROR = "Invalid username or password.";

    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9][A-Za-z0-9 \\-]{0,29}");
    private static final Pattern UNIT = Pattern.compile("[A-Za-z]{1,10}");
    private static final Pattern USERNAME = Pattern.compile("[a-z0-9_]{3,20}");
    private static final Pattern NUMBER = Pattern.compile("\\d{1,9}(\\.\\d{1,3})?");

    public static void main(String[] args) {
        try {
            Store.load();
            if (Store.users.isEmpty()) firstRunSetup();
            while (true) {
                User user = login();
                if (user == null) break;
                runMenu(user);
            }
            System.out.println("Goodbye.");
        } catch (Exception e) {
            // Safe error message: no stack trace or technical details for the user.
            System.out.println("Something went wrong. Please restart the program.");
        }
    }

    // ---------------------------------------------------------------- login

    private static void firstRunSetup() throws Exception {
        System.out.println("First run: create the manager account.");
        String username = readUsername("Manager username: ");
        char[] password = createPassword(username);
        addUser(username, User.MANAGER, password);
        System.out.println("Manager account created.");
    }

    private static User login() throws Exception {
        int sessionFails = 0;
        while (sessionFails < MAX_SESSION_FAILS) {
            System.out.println("\n=== Restaurant Inventory System ===");
            String name = readLine("Username (or 'exit'): ").toLowerCase();
            if (name.equals("exit")) return null;
            char[] password = readPassword("Password: ");
            User u = Store.users.get(name);

            if (u == null) {
                Security.dummyHash(password);            // same delay as a real account
                sessionFails++;
                System.out.println(LOGIN_ERROR);
            } else if (u.isLocked()) {
                sessionFails++;
                System.out.println("This account is locked. Try again in " + u.minutesLeft() + " minute(s).");
            } else if (Security.matches(password, u.getSalt(), u.getHash())) {
                u.resetFailedAttempts();
                Store.saveUsers();
                Arrays.fill(password, ' ');
                return u;
            } else {
                u.addFailedAttempt();
                if (u.getFailedAttempts() >= MAX_ACCOUNT_FAILS) u.lock(LOCK_MINUTES);
                Store.saveUsers();
                sessionFails++;
                System.out.println(LOGIN_ERROR);
            }
            Arrays.fill(password, ' ');
        }
        System.out.println("Too many failed attempts. The program will close.");
        return null;
    }

    // ---------------------------------------------------------------- menus

    private static void runMenu(User user) throws Exception {
        boolean running = true;
        while (running) {
            System.out.println("\n--- Menu: " + user.getUsername() + " (" + user.getRole() + ") ---");
            int max;
            if (user.isManager()) {
                System.out.println("1. Add item\n2. Receive delivery\n3. Use stock\n4. View stock\n5. Low-stock alerts");
                System.out.println("6. Add dish recipe\n7. Dish cost\n8. Manage users\n0. Log out");
                max = 8;
            } else {
                System.out.println("1. Use stock\n2. View stock\n3. Low-stock alerts\n0. Log out");
                max = 3;
            }
            int choice = readInt("Choose: ", 0, max);
            if (choice == 0) {
                running = false;
            } else if (user.isManager()) {
                managerChoice(choice, user);
            } else {
                staffChoice(choice);
            }
        }
    }

    private static void managerChoice(int choice, User me) throws Exception {
        switch (choice) {
            case 1: addItem(); break;
            case 2: receiveDelivery(); break;
            case 3: useStock(); break;
            case 4: viewStock(true); break;
            case 5: lowStock(); break;
            case 6: addDish(); break;
            case 7: dishCost(); break;
            case 8: manageUsers(); break;
            default: break;
        }
    }

    private static void staffChoice(int choice) throws Exception {
        switch (choice) {
            case 1: useStock(); break;
            case 2: viewStock(false); break;     // staff never see prices
            case 3: lowStock(); break;
            default: break;
        }
    }

    // ---------------------------------------------------------------- stock features

    private static void addItem() throws Exception {
        String name = readName("Item name: ");
        if (nameExists(name)) {
            System.out.println("An item or dish with that name already exists.");
            return;
        }
        String unit = readUnit("Unit (for example kg, l, pcs): ");
        double qty = readNumber("Starting quantity: ", 0, 100000, true);
        double min = readNumber("Minimum level: ", 0, 100000, true);
        double price = readNumber("Price per " + unit + ": ", 0, 1000000, true);
        Store.items.put(name.toLowerCase(), new Item(name, qty, unit, min, price));
        Store.saveItems();
        System.out.println("Item added.");
    }

    private static void receiveDelivery() throws Exception {
        Item it = pickItem("Item received: ");
        if (it == null) return;
        double amount = readNumber("Amount received (" + it.getUnit() + "): ", 0, 100000, false);
        it.add(amount);
        Store.saveItems();
        System.out.println("Updated. Stock is now " + fmt(it.getQuantity()) + " " + it.getUnit() + ".");
    }

    private static void useStock() throws Exception {
        Item it = pickItem("Item used: ");
        if (it == null) return;
        double amount = readNumber("Amount used (" + it.getUnit() + "): ", 0, 100000, false);
        if (amount > it.getQuantity()) {
            System.out.println("Not enough stock. Available: " + fmt(it.getQuantity()) + " " + it.getUnit() + ".");
            return;
        }
        it.remove(amount);
        Store.saveItems();                       // saved immediately, so the number is always current
        System.out.println("Recorded. Remaining: " + fmt(it.getQuantity()) + " " + it.getUnit() + ".");
        if (it.isLow()) {
            System.out.println("ALERT: " + it.getName() + " is below the minimum of " + fmt(it.getMinLevel()) + " " + it.getUnit() + ".");
        }
    }

    private static void viewStock(boolean showPrices) {
        if (Store.items.isEmpty()) {
            System.out.println("No items yet.");
            return;
        }
        System.out.println();
        for (Item i : Store.items.values()) {
            String line = String.format(Locale.US, "%-24s %10s %-6s (min %s)", i.getName(), fmt(i.getQuantity()), i.getUnit(), fmt(i.getMinLevel()));
            if (showPrices) line += String.format(Locale.US, "  price %.2f", i.getUnitPrice());
            if (i.isLow()) line += "  LOW";
            System.out.println(line);
        }
    }

    private static void lowStock() {
        boolean found = false;
        for (Item i : Store.items.values()) {
            if (i.isLow()) {
                System.out.println("LOW: " + i.getName() + " has " + fmt(i.getQuantity()) + " " + i.getUnit() + " (minimum " + fmt(i.getMinLevel()) + ").");
                found = true;
            }
        }
        if (!found) System.out.println("All items are above their minimum level.");
    }

    // ---------------------------------------------------------------- recipes and recursion

    private static void addDish() throws Exception {
        String name = readName("Dish name: ");
        if (nameExists(name)) {
            System.out.println("An item or dish with that name already exists.");
            return;
        }
        Map<String, Double> parts = new java.util.LinkedHashMap<>();
        System.out.println("Add ingredients or sub-dishes one by one. Press Enter on an empty name to finish.");
        while (true) {
            String part = readLine("Ingredient or sub-dish: ").toLowerCase();
            if (part.isEmpty()) {
                if (parts.isEmpty()) {
                    System.out.println("A dish needs at least one component.");
                    continue;
                }
                break;
            }
            if (!Store.items.containsKey(part) && !Store.recipes.containsKey(part)) {
                System.out.println("No item or dish with that name. Add it first.");
                continue;
            }
            double qty = readNumber("Quantity of " + part + " per portion: ", 0, 100000, false);
            parts.put(part, qty);
        }
        Store.recipes.put(name.toLowerCase(), parts);
        Store.saveRecipes();
        System.out.println("Dish saved.");
    }

    private static void dishCost() {
        if (Store.recipes.isEmpty()) {
            System.out.println("No dishes yet.");
            return;
        }
        System.out.println("Dishes: " + String.join(", ", Store.recipes.keySet()));
        String name = readName("Dish name: ").toLowerCase();
        if (!Store.recipes.containsKey(name)) {
            System.out.println("No such dish.");
            return;
        }
        System.out.println(String.format(Locale.US, "Cost of one portion of %s: %.2f", name, cost(name)));
    }

    /**
     * Recursive cost. A dish is made of parts. A part is either a stock item (base case: quantity x price)
     * or another dish (recursive case: quantity x cost of that dish).
     * A dish can only use parts that already exist, so a dish can never contain itself.
     */
    private static double cost(String dish) {
        double total = 0;
        for (Map.Entry<String, Double> part : Store.recipes.get(dish).entrySet()) {
            String partName = part.getKey();
            double qty = part.getValue();
            if (Store.recipes.containsKey(partName)) {
                total += qty * cost(partName);                              // sub-dish: recurse
            } else {
                total += qty * Store.items.get(partName).getUnitPrice();    // ingredient: stop
            }
        }
        return total;
    }

    // ---------------------------------------------------------------- user management

    private static void manageUsers() throws Exception {
        boolean back = false;
        while (!back) {
            System.out.println("\n1. Add user\n2. Unlock user\n3. List users\n0. Back");
            int choice = readInt("Choose: ", 0, 3);
            switch (choice) {
                case 1:
                    String username = readUsername("New username (3-20 letters, digits or _): ");
                    if (Store.users.containsKey(username)) {
                        System.out.println("That username is taken.");
                        break;
                    }
                    int roleChoice = readInt("Role (1 = Kitchen staff, 2 = Manager): ", 1, 2);
                    char[] password = createPassword(username);
                    addUser(username, roleChoice == 2 ? User.MANAGER : User.STAFF, password);
                    System.out.println("User created.");
                    break;
                case 2:
                    User u = Store.users.get(readUsername("Username to unlock: "));
                    if (u == null) {
                        System.out.println("No such user.");
                    } else {
                        u.resetFailedAttempts();
                        Store.saveUsers();
                        System.out.println("Account unlocked.");
                    }
                    break;
                case 3:
                    for (User x : Store.users.values()) {
                        System.out.println(x.getUsername() + "  " + x.getRole() + (x.isLocked() ? "  LOCKED" : ""));
                    }
                    break;
                default:
                    back = true;
                    break;
            }
        }
    }

    private static void addUser(String username, String role, char[] password) throws Exception {
        byte[] salt = Security.newSalt();
        byte[] hash = Security.hash(password, salt);
        Arrays.fill(password, ' ');
        Store.users.put(username, new User(username, role, salt, hash, 0, 0));
        Store.saveUsers();
    }

    private static char[] createPassword(String username) {
        while (true) {
            char[] p1 = readPassword("Password: ");
            String problem = Security.passwordProblem(p1, username);
            if (problem != null) {
                System.out.println(problem);
                continue;
            }
            char[] p2 = readPassword("Repeat password: ");
            if (!Arrays.equals(p1, p2)) {
                System.out.println("Passwords do not match.");
                continue;
            }
            return p1;
        }
    }

    // ---------------------------------------------------------------- input helpers (validation)

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }

    private static char[] readPassword(String prompt) {
        Console console = System.console();          // hides typing when available
        if (console != null) {
            char[] p = console.readPassword("%s", prompt);
            if (p != null) return p;
        }
        return readLine(prompt).toCharArray();
    }

    private static int readInt(String prompt, int min, int max) {
        while (true) {
            String s = readLine(prompt);
            if (s.matches("\\d{1,9}")) {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) return v;
            }
            System.out.println("Please enter a whole number from " + min + " to " + max + ".");
        }
    }

    private static double readNumber(String prompt, double min, double max, boolean minAllowed) {
        while (true) {
            String s = readLine(prompt);
            if (!NUMBER.matcher(s).matches()) {
                System.out.println("Enter a plain number such as 2 or 2.5.");
                continue;
            }
            double v = Double.parseDouble(s);
            boolean tooLow = minAllowed ? v < min : v <= min;
            if (tooLow || v > max) {
                System.out.println("The value must be " + (minAllowed ? "at least " : "more than ") + fmt(min) + " and at most " + fmt(max) + ".");
                continue;
            }
            return v;
        }
    }

    private static String readName(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (NAME.matcher(s).matches()) return s;
            System.out.println("Use 1-30 letters, digits, spaces or hyphens.");
        }
    }

    private static String readUnit(String prompt) {
        while (true) {
            String s = readLine(prompt);
            if (UNIT.matcher(s).matches()) return s.toLowerCase();
            System.out.println("Use 1-10 letters, for example kg.");
        }
    }

    private static String readUsername(String prompt) {
        while (true) {
            String s = readLine(prompt).toLowerCase();
            if (USERNAME.matcher(s).matches()) return s;
            System.out.println("Use 3-20 lowercase letters, digits or underscores.");
        }
    }

    private static Item pickItem(String prompt) {
        Item it = Store.items.get(readName(prompt).toLowerCase());
        if (it == null) System.out.println("Item not found.");
        return it;
    }

    private static boolean nameExists(String name) {
        String key = name.toLowerCase();
        return Store.items.containsKey(key) || Store.recipes.containsKey(key);
    }

    private static String fmt(double v) {
        return BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
    }
}
