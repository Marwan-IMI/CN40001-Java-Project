import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Holds all data in memory and saves it to text files in the data folder. */
public class Store {
    private static final Path DIR = Paths.get("data");
    private static final Path USERS_FILE = DIR.resolve("users.txt");
    private static final Path ITEMS_FILE = DIR.resolve("items.txt");
    private static final Path RECIPES_FILE = DIR.resolve("recipes.txt");

    // Keys are lowercase names, so "Tomatoes" and "tomatoes" are the same thing.
    public static final Map<String, User> users = new LinkedHashMap<>();
    public static final Map<String, Item> items = new LinkedHashMap<>();
    public static final Map<String, Map<String, Double>> recipes = new LinkedHashMap<>();

    public static void load() throws IOException {
        Files.createDirectories(DIR);
        users.clear();
        items.clear();
        recipes.clear();
        if (Files.exists(USERS_FILE)) {
            for (String line : Files.readAllLines(USERS_FILE)) {
                String[] p = line.split("\\|");
                if (p.length != 6) continue;            // skip damaged lines
                try {
                    users.put(p[0], new User(p[0], p[1], Security.decode(p[2]), Security.decode(p[3]),
                            Integer.parseInt(p[4]), Long.parseLong(p[5])));
                } catch (IllegalArgumentException e) {
                    // skip damaged line
                }
            }
        }
        if (Files.exists(ITEMS_FILE)) {
            for (String line : Files.readAllLines(ITEMS_FILE)) {
                String[] p = line.split("\\|");
                if (p.length != 5) continue;
                try {
                    items.put(p[0].toLowerCase(), new Item(p[0], Double.parseDouble(p[1]), p[2],
                            Double.parseDouble(p[3]), Double.parseDouble(p[4])));
                } catch (NumberFormatException e) {
                    // skip damaged line
                }
            }
        }
        if (Files.exists(RECIPES_FILE)) {
            for (String line : Files.readAllLines(RECIPES_FILE)) {
                String[] p = line.split("\\|");
                if (p.length != 2) continue;
                Map<String, Double> parts = new LinkedHashMap<>();
                try {
                    for (String piece : p[1].split(",")) {
                        String[] kv = piece.split(":");
                        parts.put(kv[0], Double.parseDouble(kv[1]));
                    }
                    recipes.put(p[0], parts);
                } catch (RuntimeException e) {
                    // skip damaged line
                }
            }
        }
    }

    public static void saveUsers() throws IOException {
        List<String> lines = new ArrayList<>();
        for (User u : users.values()) {
            lines.add(u.getUsername() + "|" + u.getRole() + "|" + Security.encode(u.getSalt()) + "|"
                    + Security.encode(u.getHash()) + "|" + u.getFailedAttempts() + "|" + u.getLockedUntil());
        }
        Files.write(USERS_FILE, lines);
    }

    public static void saveItems() throws IOException {
        List<String> lines = new ArrayList<>();
        for (Item i : items.values()) {
            lines.add(i.getName() + "|" + i.getQuantity() + "|" + i.getUnit() + "|" + i.getMinLevel() + "|" + i.getUnitPrice());
        }
        Files.write(ITEMS_FILE, lines);
    }

    public static void saveRecipes() throws IOException {
        List<String> lines = new ArrayList<>();
        for (Map.Entry<String, Map<String, Double>> dish : recipes.entrySet()) {
            StringBuilder sb = new StringBuilder();
            for (Map.Entry<String, Double> part : dish.getValue().entrySet()) {
                if (sb.length() > 0) sb.append(",");
                sb.append(part.getKey()).append(":").append(part.getValue());
            }
            lines.add(dish.getKey() + "|" + sb);
        }
        Files.write(RECIPES_FILE, lines);
    }
}
