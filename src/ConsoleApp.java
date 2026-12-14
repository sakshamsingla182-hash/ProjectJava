
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Scanner;
import java.util.stream.Collectors;

/** Console version of Voyage Verse. Run this class. */
public class ConsoleApp {
    private static final Scanner in = new Scanner(System.in);
    private static final UserDao users = new UserDao();
    private static final PlaceDao places = new PlaceDao();
    private static final BucketDao buckets = new BucketDao();
    private static User current = null;   // null = nobody logged in

    public static void main(String[] args) {
        System.out.println("=====================================");
        System.out.println("   VOYAGE VERSE  -  Trip Planner");
        System.out.println("=====================================");
        boolean running = true;
        while (running) {
            try {
                running = (current == null) ? guestMenu() : userMenu();
            } catch (VoyageException e) {
                System.out.println("! " + e.getMessage());
            }
        }
        System.out.println("Thank you for using Voyage Verse. Bye!");
    }

    // ---------------- input helpers ----------------

    private static String readLine(String prompt) {
        System.out.print(prompt);
        return in.hasNextLine() ? in.nextLine().trim() : "0";   // "0" when input ends
    }

    private static int readInt(String prompt) {
        while (true) {
            String s = readLine(prompt);
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    private static String rs(double amount) {
        return String.format("Rs.%,.2f", amount);
    }

    // ---------------- main menus ----------------

    private static boolean guestMenu() throws VoyageException {
        System.out.println("\n--- MAIN MENU ---");
        System.out.println("1. Register");
        System.out.println("2. Login");
        System.out.println("3. Browse cities");
        System.out.println("0. Exit");
        switch (readInt("Choose: ")) {
            case 1: register(); break;
            case 2: login(); break;
            case 3: browseCities(); break;
            case 0: return false;
            default: System.out.println("Invalid choice.");
        }
        return true;
    }

    private static boolean userMenu() throws VoyageException {
        System.out.println("\n--- MENU (logged in as " + current.getName() + ") ---");
        System.out.println("1. Browse / search cities");
        System.out.println("2. My trip bucket");
        System.out.println("3. My saved trips");
        System.out.println("4. Logout");
        System.out.println("0. Exit");
        switch (readInt("Choose: ")) {
            case 1: browseCities(); break;
            case 2: bucketMenu(); break;
            case 3: showTrips(); break;
            case 4:
                ActivityLogger.log("LOGOUT " + current.getEmail());
                current = null;
                System.out.println("Logged out successfully.");
                break;
            case 0: return false;
            default: System.out.println("Invalid choice.");
        }
        return true;
    }

    // ---------------- accounts ----------------

    private static void register() throws VoyageException {
        String name = readLine("Full name: ");
        String email = readLine("Email: ").toLowerCase();
        String password = readLine("Password (6+ characters): ");
        if (name.isEmpty() || email.isEmpty() || password.isEmpty()) {
            throw new VoyageException("All fields are required.");
        }
        if (!email.contains("@") || !email.contains(".")) {
            throw new VoyageException("Please enter a valid email address.");
        }
        if (password.length() < 6) {
            throw new VoyageException("Password must be at least 6 characters.");
        }
        users.register(name, email, password);
        ActivityLogger.log("REGISTER " + email);
        System.out.println("Registration successful. Please login.");
    }

    private static void login() throws VoyageException {
        String email = readLine("Email: ").toLowerCase();
        String password = readLine("Password: ");
        User u = users.login(email, password);
        if (u == null) {
            throw new VoyageException("Wrong email or password.");
        }
        current = u;
        ActivityLogger.log("LOGIN " + email);
        System.out.println("Welcome, " + u.getName() + "!");
    }

    // ---------------- browsing cities ----------------

    private static void browseCities() throws VoyageException {
        String q = readLine("\nSearch city or state: ").toLowerCase();

        System.out.println("States:");
        for (State s : places.getStates()) {
            System.out.printf("  %2d. %s%n", s.getId(), s.getName());
        }
        int stateId = readInt("State id to filter: ");

        System.out.println("Sort: 1. City A-Z   2. City Z-A   3. By state");
        int sortChoice = readInt("Choose sort: ");
        Comparator<City> byName = (a, b) -> a.getName().compareToIgnoreCase(b.getName());
        Comparator<City> cmp;
        if (sortChoice == 2) {
            cmp = byName.reversed();
        } else if (sortChoice == 3) {
            cmp = (a, b) -> {
                int c = a.getStateName().compareToIgnoreCase(b.getStateName());
                return c != 0 ? c : a.getName().compareToIgnoreCase(b.getName());
            };
        } else {
            cmp = byName;
        }

        List<City> result = places.getCities().stream()
                .filter(c -> stateId == 0 || c.getStateId() == stateId)
                .filter(c -> q.isEmpty()
                        || c.getName().toLowerCase().contains(q)
                        || c.getStateName().toLowerCase().contains(q))
                .sorted(cmp)
                .collect(Collectors.toList());

        if (result.isEmpty()) {
            System.out.println("No city matches your search.");
            return;
        }
        System.out.println("\n" + result.size() + " city(ies) found:");
        System.out.printf("%-5s %-15s %s%n", "ID", "City", "State");
        for (City c : result) {
            System.out.printf("%-5d %-15s %s%n", c.getId(), c.getName(), c.getStateName());
        }
        int id = readInt("\nEnter city id to open (0 = back): ");
        if (id != 0) {
            cityMenu(places.getCity(id));
        }
    }

    // ---------------- one city ----------------

    private static void cityMenu(City city) throws VoyageException {
        boolean open = true;
        while (open) {
            System.out.println("\n=== " + city.getName() + ", " + city.getStateName() + " ===");
            System.out.println("1. Places to visit");
            System.out.println("2. Hotels");
            System.out.println("3. Rent a car");
            System.out.println("4. Rent a bike");
            System.out.println("5. MAGIC  - add the cheapest trip to bucket");
            System.out.println("6. LUXURY - add the most expensive trip to bucket");
            System.out.println("7. Add a single item to bucket");
            System.out.println("0. Back");
            try {
                switch (readInt("Choose: ")) {
                    case 1: {
                        List<Destination> d = places.getDestinations(city.getId());
                        Util.sortBy(d, chooseSort());
                        printItems("Places to visit (price per person)", d);
                        break;
                    }
                    case 2: {
                        List<Hotel> h = places.getHotels(city.getId());
                        Util.sortBy(h, chooseSort());
                        printItems("Hotels (price per night)", h);
                        break;
                    }
                    case 3: showVehicles(city, "CAR"); break;
                    case 4: showVehicles(city, "BIKE"); break;
                    case 5: autoPick(city, true); break;
                    case 6: autoPick(city, false); break;
                    case 7: addSingle(city); break;
                    case 0: open = false; break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (VoyageException e) {
                System.out.println("! " + e.getMessage());
            }
        }
    }

    private static String chooseSort() {
        System.out.println("Sort: 1. Price low-high  2. Price high-low  3. Name  4. Rating");
        switch (readInt("Choose sort: ")) {
            case 2: return "price_desc";
            case 3: return "name";
            case 4: return "rating";
            default: return "price_asc";
        }
    }

    private static void showVehicles(City city, String type) throws VoyageException {
        List<Vehicle> v = places.getVehicles(city.getId(), type);
        Util.sortBy(v, chooseSort());
        printItems((type.equals("CAR") ? "Cars" : "Bikes") + " for rent (price per day)", v);
    }

    private static void printItems(String title, List<? extends TripItem> list) {
        System.out.println("\n" + title);
        if (list.isEmpty()) {
            System.out.println("  (nothing available)");
            return;
        }
        System.out.printf("%-5s %-38s %-13s %s%n", "ID", "Name", "Info", "Price");
        for (TripItem it : list) {
            String info;
            if (it instanceof Destination) {
                info = ((Destination) it).getCategory();
            } else if (it instanceof Hotel) {
                info = it.getRating() + " star";
            } else {
                info = ((Vehicle) it).getVehicleType();
            }
            System.out.printf("%-5d %-38s %-13s %s%n", it.getId(), it.getName(), info, rs(it.getPrice()));
        }
    }

    private static boolean needLogin() {
        if (current == null) {
            System.out.println("Please login first (go back and choose Login from the main menu).");
            return true;
        }
        return false;
    }

    private static void addSingle(City city) throws VoyageException {
        if (needLogin()) {
            return;
        }
        System.out.println("What do you want to add?  1. Place   2. Hotel   3. Vehicle");
        int t = readInt("Choose: ");
        String type = t == 1 ? "DESTINATION" : t == 2 ? "HOTEL" : t == 3 ? "VEHICLE" : "";
        if (type.isEmpty()) {
            throw new VoyageException("Invalid choice.");
        }
        int id = readInt("Item id (from the list): ");
        int qty = readInt("Quantity (people / nights / days): ");
        if (qty < 1 || qty > 30) {
            throw new VoyageException("Quantity must be between 1 and 30.");
        }
        TripItem item = places.findItem(type, id);
        if (item.getCityId() != city.getId()) {
            throw new VoyageException("That item does not belong to " + city.getName() + ".");
        }
        buckets.add(current.getId(), item, qty, true);
        ActivityLogger.log("ADD " + current.getEmail() + " " + type + " " + item.getName() + " x" + qty);
        System.out.println(item.getName() + " added to your bucket.");
    }

    /** Magic (cheap = true) or Luxury (cheap = false): one hotel, one place, one vehicle. */
    private static void autoPick(City city, boolean cheap) throws VoyageException {
        if (needLogin()) {
            return;
        }
        List<Hotel> hotels = places.getHotels(city.getId());
        List<Destination> dests = places.getDestinations(city.getId());
        List<Vehicle> vehicles = places.getVehicles(city.getId(), null);

        List<TripItem> picks = new ArrayList<>();
        picks.add(cheap ? Util.cheapest(hotels) : Util.costliest(hotels));
        picks.add(cheap ? Util.cheapest(dests) : Util.costliest(dests));
        picks.add(cheap ? Util.cheapest(vehicles) : Util.costliest(vehicles));

        String mode = cheap ? "Magic" : "Luxury";
        int added = 0;
        System.out.println(mode + " picks for " + city.getName() + ":");
        for (TripItem item : picks) {
            if (item == null) {
                continue;
            }
            boolean isNew = buckets.add(current.getId(), item, 1, false);
            System.out.println("  " + (isNew ? "added   " : "already ") + item.getName() + "  " + rs(item.getPrice()));
            if (isNew) {
                added++;
            }
        }
        ActivityLogger.log(mode.toUpperCase() + " " + current.getEmail() + " " + city.getName());
        System.out.println(added + " new item(s) added to your bucket.");
    }

    // ---------------- bucket and trips ----------------

    private static void bucketMenu() throws VoyageException {
        boolean open = true;
        while (open) {
            List<BucketItem> items = buckets.list(current.getId());
            System.out.println("\n=== MY TRIP BUCKET ===");
            if (items.isEmpty()) {
                System.out.println("Your bucket is empty. Browse a city and add something!");
                return;
            }
            System.out.printf("%-5s %-12s %-12s %-32s %12s %4s %13s%n",
                    "ID", "City", "Type", "Item", "Price", "Qty", "Total");
            for (BucketItem b : items) {
                System.out.printf("%-5d %-12s %-12s %-32s %12s %4d %13s%n", b.getId(), b.getCityName(),
                        b.getType(), b.getName(), rs(b.getUnitPrice()), b.getQuantity(), rs(b.getTotal()));
            }
            double total = items.stream().mapToDouble(BucketItem::getTotal).sum();
            System.out.println("GRAND TOTAL: " + rs(Util.money(total)));

            System.out.println("\n1. Remove an item   2. Save as trip plan   0. Back");
            try {
                switch (readInt("Choose: ")) {
                    case 1:
                        buckets.remove(current.getId(), readInt("Bucket id to remove: "));
                        System.out.println("Removed from bucket.");
                        break;
                    case 2: {
                        String name = readLine("Name for this trip plan: ");
                        int planId = buckets.savePlan(current.getId(), name.isEmpty() ? "My Voyage" : name);
                        ActivityLogger.log("PLAN " + current.getEmail() + " #" + planId);
                        System.out.println("Trip plan saved! See it under 'My saved trips'.");
                        break;
                    }
                    case 0: open = false; break;
                    default: System.out.println("Invalid choice.");
                }
            } catch (VoyageException e) {
                System.out.println("! " + e.getMessage());
            }
        }
    }

    private static void showTrips() throws VoyageException {
        List<TripPlan> plans = buckets.listPlans(current.getId());
        System.out.println("\n=== MY SAVED TRIPS ===");
        if (plans.isEmpty()) {
            System.out.println("No saved trips yet. Fill your bucket and save it as a plan.");
            return;
        }
        for (TripPlan p : plans) {
            System.out.println("\nPlan #" + p.getId() + "  " + p.getName() + "   (" + p.getCreatedAt().substring(0, 16) + ")");
            for (BucketItem b : p.getItems()) {
                System.out.printf("   %-12s %-32s %3d x %-12s = %s%n", b.getCityName(), b.getName(),
                        b.getQuantity(), rs(b.getUnitPrice()), rs(b.getTotal()));
            }
            System.out.println("   PLAN TOTAL: " + rs(p.getTotal()));
        }
    }
}
