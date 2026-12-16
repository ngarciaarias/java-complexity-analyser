
public class ModerateComplexity {

    public String evaluateOrder(int quantity, double price, boolean member) {
        if (quantity <= 0) {
            return "Invalid quantity";
        }

        if (price < 0) {
            return "Invalid price";
        }

        double total = quantity * price;

        if (member) {
            total *= 0.9;
        }

        if (total > 500) {
            return "Premium order";
        } else if (total > 100) {
            return "Standard order";
        } else {
            return "Small order";
        }
    }

    public double calculateTax(double amount, boolean taxable) {
        if (!taxable) {
            return 0;
        }

        return amount * 0.12;
    }
}
