
import java.util.Collections;
import java.util.Comparator;
import java.util.List;


public class Util {


    public static double money(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

  
    public static <T extends Bookable> T cheapest(List<T> list) {
        return list.stream().min(Comparator.comparingDouble(Bookable::getPrice)).orElse(null);
    }

   
    public static <T extends Bookable> T costliest(List<T> list) {
        return list.stream().max(Comparator.comparingDouble(Bookable::getPrice)).orElse(null);
    }

    
    public static <T extends Bookable> void sortBy(List<T> list, String mode) {
        Comparator<Bookable> cmp;
        switch (mode) {
            case "price_desc":
                cmp = (a, b) -> Double.compare(b.getPrice(), a.getPrice());
                break;
            case "name":
                cmp = (a, b) -> a.getName().compareToIgnoreCase(b.getName());
                break;
            case "rating":
                cmp = (a, b) -> a.getRating() != b.getRating()
                        ? b.getRating() - a.getRating()
                        : Double.compare(a.getPrice(), b.getPrice());
                break;
            default:
                cmp = (a, b) -> Double.compare(a.getPrice(), b.getPrice());
        }
        Collections.sort(list, cmp);
    }
}
