public class ExampleCode {

    public int complexMethod(int a, int b, int c) {
        int result = 0;

        if (a > 0) {
            if (b > 0) {
                if (c > 0) {
                    result += a + b + c;
                } else if (c == 0) {
                    result += a + b;
                } else {
                    result += a;
                }
            } else if (b == 0) {
                if (c > 10) {
                    result += c;
                } else {
                    result -= c;
                }
            } else {
                result -= b;
            }
        } else if (a == 0) {
            if (b > 5 && c < 5) {
                result = b * c;
            } else if (b < 5 || c > 10) {
                result = b + c;
            } else {
                result = 0;
            }
        } else {
            for (int i = 0; i < Math.abs(a); i++) {
                if (i % 2 == 0) {
                    result += i;
                } else {
                    result -= i;
                }
            }
        }

        switch (b) {
            case 1:
                result += 10;
                break;
            case 2:
                result += 20;
                break;
            case 3:
                result += 30;
                break;
            default:
                result += 100;
        }

        try {
            if (c != 0) {
                result = result / c;
            } else {
                throw new ArithmeticException("Divide by zero");
            }
        } catch (ArithmeticException e) {
            result = -1;
        }

        return result;
    }
}