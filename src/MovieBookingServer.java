import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MovieBookingServer {

    // Basic Java POJO for Movie
    static class Movie {
        int id;
        String title;
        String genre;
        String duration;
        String rating;
        double price;
        List<String> languages;
        String posterUrl;

        Movie(int id, String title, String genre, String duration, String rating, double price, List<String> languages, String posterUrl) {
            this.id = id;
            this.title = title;
            this.genre = genre;
            this.duration = duration;
            this.rating = rating;
            this.price = price;
            this.languages = languages;
            this.posterUrl = posterUrl;
        }
    }

    // Basic Java POJO for Theater
    static class Theater {
        String name;
        String area;
        List<String> showtimes;

        Theater(String name, String area, List<String> showtimes) {
            this.name = name;
            this.area = area;
            this.showtimes = showtimes;
        }
    }

    // Basic Java POJO for Booking
    static class Booking {
        String bookingId;
        int movieId;
        String movieTitle;
        String language;
        String city;
        String theater;
        String showtime;
        String customerName;
        List<String> seats;
        double totalPrice;

        Booking(String bookingId, int movieId, String movieTitle, String language,
                String city, String theater, String showtime,
                String customerName, List<String> seats, double totalPrice) {
            this.bookingId = bookingId;
            this.movieId = movieId;
            this.movieTitle = movieTitle;
            this.language = language;
            this.city = city;
            this.theater = theater;
            this.showtime = showtime;
            this.customerName = customerName;
            this.seats = seats;
            this.totalPrice = totalPrice;
        }
    }

    // In-memory data storage
    private static final List<Movie> movies = new ArrayList<>();
    private static final Map<String, List<Theater>> cityTheaters = new HashMap<>();
    // Key: "movieId_city_theater_language_showtime"
    private static final Map<String, Set<String>> bookedSeatsMap = new HashMap<>();
    private static final List<Booking> bookings = new ArrayList<>();
    private static int bookingCounter = 1001;

    public static void main(String[] args) throws IOException {
        initSampleData();

        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8085"));
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        server.createContext("/api/movies", new MoviesHandler());
        server.createContext("/api/theaters", new TheatersHandler());
        server.createContext("/api/seats", new SeatsHandler());
        server.createContext("/api/book", new BookHandler());
        server.createContext("/api/bookings", new BookingsHandler());
        server.createContext("/api/cancel", new CancelHandler());
        server.createContext("/", new StaticFileHandler());

        server.setExecutor(null);
        server.start();
        System.out.println("BookMyShow-style Server started at http://localhost:" + port);
    }

    private static void initSampleData() {
        movies.add(new Movie(1, "Avengers: Doomsday", "Action / Sci-Fi", "2h 55m", "9.1/10", 350.0,
                Arrays.asList("English", "Hindi", "Tamil", "Telugu"),
                "https://www.superheromovies.net/cache/w320-jjD5dcWFusnlrz8HzlZQIPM1Xal.jpg"));
        movies.add(new Movie(2, "The Odyssey", "Action / Adventure", "2h 48m", "9.0/10", 320.0,
                Arrays.asList("English", "Hindi"),
                "https://upload.wikimedia.org/wikipedia/en/9/90/The_Odyssey_%282026_film%29_poster.jpg"));
        movies.add(new Movie(3, "Ramayana: Part 1", "Mythology / Drama", "2h 50m", "9.2/10", 300.0,
                Arrays.asList("Hindi", "Tamil", "Telugu", "English"),
                "/posters/ramayana.jpg"));
        movies.add(new Movie(4, "The Mandalorian and Grogu", "Sci-Fi / Adventure", "2h 18m", "8.6/10", 280.0,
                Arrays.asList("English", "Hindi", "Tamil"),
                "https://upload.wikimedia.org/wikipedia/en/thumb/8/8c/The_Mandalorian_and_Grogu_poster.jpg/220px-The_Mandalorian_and_Grogu_poster.jpg"));
        movies.add(new Movie(5, "Toy Story 5", "Animation / Family", "1h 52m", "8.5/10", 220.0,
                Arrays.asList("English", "Hindi"),
                "/posters/toystory5.jpg"));
        movies.add(new Movie(6, "Supergirl", "Action / Fantasy", "2h 20m", "8.4/10", 270.0,
                Arrays.asList("English", "Hindi", "Telugu"),
                "/posters/supergirl.jpg"));
        movies.add(new Movie(7, "Toxic", "Action / Thriller", "2h 42m", "8.7/10", 290.0,
                Arrays.asList("Kannada", "Hindi", "Tamil", "Telugu"),
                "/posters/toxic.jpg"));
        movies.add(new Movie(8, "Dhurandhar 2", "Action / Spy", "2h 45m", "8.8/10", 260.0,
                Arrays.asList("Hindi", "Tamil", "Telugu"),
                "/posters/dhurandhar2.jpg"));

        cityTheaters.put("Mumbai", Arrays.asList(
                new Theater("PVR: Juhu", "Juhu, Mumbai", Arrays.asList("10:30 AM", "01:45 PM", "05:30 PM", "09:15 PM")),
                new Theater("INOX: Nariman Point", "South Mumbai", Arrays.asList("11:15 AM", "03:00 PM", "07:00 PM", "10:15 PM")),
                new Theater("Cinepolis: Andheri", "Andheri West, Mumbai", Arrays.asList("10:00 AM", "02:00 PM", "06:15 PM", "09:45 PM")),
                new Theater("PVR: Lower Parel", "Phoenix Palladium, Mumbai", Arrays.asList("12:00 PM", "04:15 PM", "08:30 PM"))
        ));
        cityTheaters.put("Delhi", Arrays.asList(
                new Theater("PVR: Select Citywalk", "Saket, New Delhi", Arrays.asList("10:00 AM", "01:30 PM", "06:00 PM", "09:45 PM")),
                new Theater("Cinepolis: DLF Place", "Vasant Kunj, Delhi", Arrays.asList("12:15 PM", "04:00 PM", "08:00 PM")),
                new Theater("INOX: Nehru Place", "Nehru Place, New Delhi", Arrays.asList("11:00 AM", "02:45 PM", "07:15 PM")),
                new Theater("PVR: Vegas Mall", "Dwarka, New Delhi", Arrays.asList("10:30 AM", "03:30 PM", "09:00 PM"))
        ));
        cityTheaters.put("Bengaluru", Arrays.asList(
                new Theater("PVR: Orion Mall", "Rajajinagar, Bengaluru", Arrays.asList("10:45 AM", "02:30 PM", "06:30 PM", "10:00 PM")),
                new Theater("INOX: Garuda Mall", "MG Road, Bengaluru", Arrays.asList("11:30 AM", "03:45 PM", "07:30 PM")),
                new Theater("Cinepolis: Royal Meenakshi", "Bannerghatta Rd, Bengaluru", Arrays.asList("10:15 AM", "01:45 PM", "05:45 PM", "09:30 PM")),
                new Theater("PVR: Forum Mall", "Koramangala, Bengaluru", Arrays.asList("12:30 PM", "04:30 PM", "08:45 PM"))
        ));
        cityTheaters.put("Hyderabad", Arrays.asList(
                new Theater("AMB Cinemas", "Gachibowli, Hyderabad", Arrays.asList("10:15 AM", "02:00 PM", "06:15 PM", "09:30 PM")),
                new Theater("PVR: Panjagutta", "Panjagutta, Hyderabad", Arrays.asList("11:00 AM", "03:15 PM", "07:45 PM")),
                new Theater("Prasads Multiplex", "Necklace Road, Hyderabad", Arrays.asList("10:00 AM", "01:30 PM", "05:30 PM", "09:15 PM")),
                new Theater("INOX: GVK One", "Banjara Hills, Hyderabad", Arrays.asList("12:00 PM", "04:00 PM", "08:15 PM"))
        ));
        cityTheaters.put("Chennai", Arrays.asList(
                new Theater("Sathyam Cinemas", "Royapettah, Chennai", Arrays.asList("10:00 AM", "01:15 PM", "05:00 PM", "08:45 PM")),
                new Theater("PVR: VR Chennai", "Anna Nagar, Chennai", Arrays.asList("11:45 AM", "04:15 PM", "08:15 PM")),
                new Theater("AGS Cinemas", "T. Nagar, Chennai", Arrays.asList("10:30 AM", "02:30 PM", "06:30 PM", "09:45 PM")),
                new Theater("INOX: Marina Mall", "OMR, Chennai", Arrays.asList("11:15 AM", "03:30 PM", "07:30 PM"))
        ));
    }

    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            if (path.equals("/")) {
                path = "/index.html";
            }

            Path filePath = Paths.get("web", path.substring(1)).normalize();
            if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
                sendResponse(exchange, 404, "text/plain", "404 Not Found");
                return;
            }

            byte[] content = Files.readAllBytes(filePath);
            String contentType = "text/plain";
            if (path.endsWith(".html")) contentType = "text/html; charset=UTF-8";
            else if (path.endsWith(".jpg") || path.endsWith(".jpeg")) contentType = "image/jpeg";
            else if (path.endsWith(".png")) contentType = "image/png";
            else if (path.endsWith(".webp")) contentType = "image/webp";
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.sendResponseHeaders(200, content.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(content);
            }
        }
    }

    static class MoviesHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < movies.size(); i++) {
                Movie m = movies.get(i);
                json.append("{")
                    .append("\"id\":").append(m.id).append(",")
                    .append("\"title\":\"").append(escapeJson(m.title)).append("\",")
                    .append("\"genre\":\"").append(escapeJson(m.genre)).append("\",")
                    .append("\"duration\":\"").append(escapeJson(m.duration)).append("\",")
                    .append("\"rating\":\"").append(escapeJson(m.rating)).append("\",")
                    .append("\"price\":").append(m.price).append(",")
                    .append("\"posterUrl\":\"").append(escapeJson(m.posterUrl)).append("\",")
                    .append("\"languages\":[");
                for (int j = 0; j < m.languages.size(); j++) {
                    json.append("\"").append(escapeJson(m.languages.get(j))).append("\"");
                    if (j < m.languages.size() - 1) json.append(",");
                }
                json.append("]}");
                if (i < movies.size() - 1) json.append(",");
            }
            json.append("]");

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json.toString());
        }
    }

    static class TheatersHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
                return;
            }

            Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
            String city = params.get("city");
            String movieId = params.getOrDefault("movieId", "1");
            String language = params.getOrDefault("language", "English");
            if (city == null || !cityTheaters.containsKey(city)) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"Invalid or missing city\"}");
                return;
            }

            List<Theater> list = cityTheaters.get(city);
            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < list.size(); i++) {
                Theater t = list.get(i);
                json.append("{")
                    .append("\"name\":\"").append(escapeJson(t.name)).append("\",")
                    .append("\"area\":\"").append(escapeJson(t.area)).append("\",")
                    .append("\"showtimes\":[");
                for (int j = 0; j < t.showtimes.size(); j++) {
                    String time = t.showtimes.get(j);
                    String key = movieId + "_" + city + "_" + t.name + "_" + language + "_" + time;
                    int bookedCount = bookedSeatsMap.getOrDefault(key, new HashSet<>()).size();
                    int remaining = 40 - bookedCount;
                    json.append("{\"time\":\"").append(escapeJson(time)).append("\",\"remaining\":").append(remaining).append("}");
                    if (j < t.showtimes.size() - 1) json.append(",");
                }
                json.append("]}");
                if (i < list.size() - 1) json.append(",");
            }
            json.append("]");

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json.toString());
        }
    }

    static class SeatsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
                return;
            }

            Map<String, String> params = parseQuery(exchange.getRequestURI().getRawQuery());
            String key = params.get("movieId") + "_" + params.get("city") + "_"
                    + params.get("theater") + "_" + params.get("language") + "_" + params.get("showtime");

            Set<String> booked = bookedSeatsMap.getOrDefault(key, new HashSet<>());

            StringBuilder json = new StringBuilder("{\"bookedSeats\":[");
            int idx = 0;
            for (String seat : booked) {
                json.append("\"").append(escapeJson(seat)).append("\"");
                if (idx < booked.size() - 1) json.append(",");
                idx++;
            }
            json.append("]}");

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json.toString());
        }
    }

    static class BookHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
                return;
            }

            String body = readBody(exchange.getRequestBody());
            Map<String, String> params = parseQuery(body);

            String movieIdStr = params.get("movieId");
            String language = params.get("language");
            String city = params.get("city");
            String theater = params.get("theater");
            String showtime = params.get("showtime");
            String customerName = params.get("customerName");
            String seatsStr = params.get("seats");

            if (movieIdStr == null || language == null || city == null || theater == null
                    || showtime == null || customerName == null || seatsStr == null
                    || customerName.trim().isEmpty() || seatsStr.trim().isEmpty()) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"All fields are required.\"}");
                return;
            }

            int movieId;
            try {
                movieId = Integer.parseInt(movieIdStr);
            } catch (NumberFormatException e) {
                sendResponse(exchange, 400, "application/json", "{\"error\":\"Invalid movieId.\"}");
                return;
            }

            Movie movie = null;
            for (Movie m : movies) {
                if (m.id == movieId) {
                    movie = m;
                    break;
                }
            }
            if (movie == null) {
                sendResponse(exchange, 404, "application/json", "{\"error\":\"Movie not found.\"}");
                return;
            }

            List<String> requestedSeats = new ArrayList<>();
            for (String s : seatsStr.split(",")) {
                String trimmed = s.trim();
                if (!trimmed.isEmpty()) {
                    requestedSeats.add(trimmed);
                }
            }

            String key = movieId + "_" + city + "_" + theater + "_" + language + "_" + showtime;
            synchronized (bookedSeatsMap) {
                Set<String> booked = bookedSeatsMap.computeIfAbsent(key, k -> new HashSet<>());
                for (String seat : requestedSeats) {
                    if (booked.contains(seat)) {
                        sendResponse(exchange, 409, "application/json",
                                "{\"error\":\"Seat " + escapeJson(seat) + " is already booked.\"}");
                        return;
                    }
                }
                booked.addAll(requestedSeats);
            }

            double totalPrice = requestedSeats.size() * movie.price;
            String bookingId = "BMS" + (bookingCounter++);
            Booking booking = new Booking(bookingId, movie.id, movie.title, language,
                    city, theater, showtime, customerName.trim(), requestedSeats, totalPrice);
            bookings.add(booking);

            String json = "{"
                    + "\"bookingId\":\"" + bookingId + "\","
                    + "\"movieTitle\":\"" + escapeJson(movie.title) + "\","
                    + "\"language\":\"" + escapeJson(language) + "\","
                    + "\"city\":\"" + escapeJson(city) + "\","
                    + "\"theater\":\"" + escapeJson(theater) + "\","
                    + "\"showtime\":\"" + escapeJson(showtime) + "\","
                    + "\"customerName\":\"" + escapeJson(booking.customerName) + "\","
                    + "\"seats\":\"" + escapeJson(String.join(", ", requestedSeats)) + "\","
                    + "\"totalPrice\":" + totalPrice
                    + "}";

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json);
        }
    }

    static class BookingsHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
                return;
            }

            StringBuilder json = new StringBuilder("[");
            for (int i = 0; i < bookings.size(); i++) {
                Booking b = bookings.get(i);
                json.append("{")
                    .append("\"bookingId\":\"").append(escapeJson(b.bookingId)).append("\",")
                    .append("\"movieTitle\":\"").append(escapeJson(b.movieTitle)).append("\",")
                    .append("\"language\":\"").append(escapeJson(b.language)).append("\",")
                    .append("\"city\":\"").append(escapeJson(b.city)).append("\",")
                    .append("\"theater\":\"").append(escapeJson(b.theater)).append("\",")
                    .append("\"showtime\":\"").append(escapeJson(b.showtime)).append("\",")
                    .append("\"customerName\":\"").append(escapeJson(b.customerName)).append("\",")
                    .append("\"seats\":\"").append(escapeJson(String.join(", ", b.seats))).append("\",")
                    .append("\"totalPrice\":").append(b.totalPrice)
                    .append("}");
                if (i < bookings.size() - 1) json.append(",");
            }
            json.append("]");

            sendResponse(exchange, 200, "application/json; charset=UTF-8", json.toString());
        }
    }

    static class CancelHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendResponse(exchange, 405, "application/json", "{\"error\":\"Method not allowed\"}");
                return;
            }

            String body = readBody(exchange.getRequestBody());
            Map<String, String> params = parseQuery(body);
            String bookingId = params.get("bookingId");

            Booking found = null;
            for (Booking b : bookings) {
                if (b.bookingId.equals(bookingId != null ? bookingId.trim() : "")) {
                    found = b;
                    break;
                }
            }

            if (found == null) {
                sendResponse(exchange, 404, "application/json", "{\"error\":\"Booking not found\"}");
                return;
            }

            bookings.remove(found);
            String key = found.movieId + "_" + found.city + "_" + found.theater + "_" + found.language + "_" + found.showtime;
            Set<String> booked = bookedSeatsMap.get(key);
            if (booked != null) {
                booked.removeAll(found.seats);
            }

            sendResponse(exchange, 200, "application/json", "{\"message\":\"Booking cancelled\"}");
        }
    }

    private static void sendResponse(HttpExchange exchange, int status, String contentType, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String readBody(InputStream is) throws IOException {
        return new String(is.readAllBytes(), StandardCharsets.UTF_8);
    }

    private static Map<String, String> parseQuery(String query) {
        Map<String, String> result = new HashMap<>();
        if (query == null || query.isEmpty()) return result;
        for (String pair : query.split("&")) {
            int idx = pair.indexOf('=');
            if (idx > 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                result.put(key, val);
            }
        }
        return result;
    }

    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
