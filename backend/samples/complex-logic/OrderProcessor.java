public class OrderProcessor {
    public double calculateDiscount(double amount, int customerType, boolean isHoliday, int itemsCount) {
        double discount = 0.0;

        if (amount > 1000) {
            if (customerType == 1) { // VIP
                if (isHoliday) {
                    if (itemsCount > 10) {
                        discount = amount * 0.25;
                    } else {
                        discount = amount * 0.20;
                    }
                } else {
                    if (itemsCount > 5) {
                        discount = amount * 0.15;
                    } else {
                        discount = amount * 0.10;
                    }
                }
            } else if (customerType == 2) { // Regular
                if (isHoliday) {
                    discount = amount * 0.10;
                } else {
                    if (amount > 5000) {
                        discount = amount * 0.05;
                    } else {
                        discount = amount * 0.02;
                    }
                }
            } else { // Guest
                if (isHoliday && itemsCount > 20) {
                    discount = amount * 0.05;
                }
            }
        } else if (amount > 500) {
            if (customerType == 1) {
                discount = amount * 0.08;
            } else if (customerType == 2 && isHoliday) {
                discount = amount * 0.05;
            }
        }

        // Additional complex logic
        for (int i = 0; i < itemsCount; i++) {
            if (i % 2 == 0) {
                discount += 1.0;
                if (discount > amount * 0.3) {
                    discount = amount * 0.3;
                    break;
                }
            } else {
                for (int j = 0; j < i; j++) {
                    if (j == 5) {
                        discount += 0.5;
                    }
                }
            }
        }

        return discount;
    }

    public void complexProcess(int x, int y, int z) {
        while (x > 0) {
            if (y > 0) {
                switch (z) {
                    case 1:
                        if (x > y) x -= y;
                        else y -= x;
                        break;
                    case 2:
                        for (int i = 0; i < x; i++) {
                            if (i % y == 0) {
                                System.out.println("Match");
                            }
                        }
                        break;
                    default:
                        z = (x + y) / 2;
                }
            } else {
                y = 10;
            }
            x--;
        }
    }
}
