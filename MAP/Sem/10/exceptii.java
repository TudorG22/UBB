public class exceptii {
    public static void main(String[] args) {
        // 1. Tratarea unei exceptii
        try {
            System.out.println(10 / 0);
        } catch (ArithmeticException e) {
            System.out.println("Nu se poate imparti la zero.");
        }

        // 2. Mai multe blocuri catch
        try {
            String text = "abc";
            //String text = "0";
            int numar = Integer.parseInt(text);
            System.out.println(10 / numar);
        } catch (NumberFormatException e) {
            System.out.println("Textul nu este un numar.");
        } catch (ArithmeticException e) {
            System.out.println("Nu se poate imparti la zero.");
        }
    }
}
