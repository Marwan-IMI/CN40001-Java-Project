/** One stock item, for example tomatoes: 5 kg, minimum 3 kg, price 2.50 per kg. */
public class Item {
    private final String name;
    private double quantity;
    private final String unit;
    private final double minLevel;
    private final double unitPrice;

    public Item(String name, double quantity, String unit, double minLevel, double unitPrice) {
        this.name = name;
        this.quantity = quantity;
        this.unit = unit;
        this.minLevel = minLevel;
        this.unitPrice = unitPrice;
    }

    public String getName() { return name; }
    public double getQuantity() { return quantity; }
    public String getUnit() { return unit; }
    public double getMinLevel() { return minLevel; }
    public double getUnitPrice() { return unitPrice; }

    public void add(double amount) { quantity = round(quantity + amount); }
    public void remove(double amount) { quantity = round(quantity - amount); }
    public boolean isLow() { return quantity < minLevel; }

    private static double round(double v) { return Math.round(v * 1000) / 1000.0; }
}
