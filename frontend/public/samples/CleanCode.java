
public class CleanCode {

    public double calculateAverage(double first, double second) {
        return (first + second) / 2;
    }

    public boolean isPassing(int grade) {
        return grade >= 50;
    }

    public String formatName(String firstName, String lastName) {
        return firstName + " " + lastName;
    }

    public int calculateDiscount(int price, int discountPercentage) {
        return price - (price * discountPercentage / 100);
    }
}
