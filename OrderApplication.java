import java.util.*;
import java.util.concurrent.BlockingQueue;

public class OrderApplication {

    private BlockingQueue<Order> dbQueue;
    private Map<String, Security> validSecurities = new HashMap<>();

    // Constructor
    public OrderApplication(BlockingQueue<Order> dbQueue) {
        this.dbQueue = dbQueue;
    }

    // Load securities from DB into memory
    public void loadSecurities() {

        try (java.sql.Connection conn = java.sql.DriverManager.getConnection(
                "jdbc:mysql://localhost:3306/trading_system", "root", "saumyamysql")) {

            String sql = "SELECT * FROM security_master";
            java.sql.Statement stmt = conn.createStatement();
            java.sql.ResultSet rs = stmt.executeQuery(sql);

            while (rs.next()) {
                String symbol = rs.getString("symbol");
                String type = rs.getString("security_type");
                int lot = rs.getInt("lot_size");

                validSecurities.put(symbol, new Security(symbol, type, lot));
            }

            System.out.println("Securities Loaded: " + validSecurities.keySet());

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Main processing logic
    public void start() throws InterruptedException {

        System.out.println("OrderApplication started...");

        // Test symbols (valid + invalid)
        String[] testSymbols = {"GOOG", "MSFT", "INVALID_CO", "IBM", "FAKE"};

        for (int i = 1; i <= 5; i++) {

            String clOrdId = "CL" + i;
            String symbol = testSymbols[i - 1];
            char side = 'B';
            double price = 150 + i;
            double qty = 10 + i;

            System.out.println("ORDER RECEIVED: " + clOrdId + " | Symbol: " + symbol);

            // Step 1: Validate symbol using in-memory map
            if (!validSecurities.containsKey(symbol)) {
                System.out.println("Rejected: Unknown Symbol " + symbol);
                continue;
            }

            // Step 2: Validate price & quantity
            if (price <= 0 || qty <= 0) {
                System.out.println("Order Rejected: Invalid Price/Qty for " + clOrdId);
                continue;
            }

            // Step 3: ACK simulation
            System.out.println("Order Accepted: " + clOrdId);

            // Step 4: Create Order object
            Order order = new Order(
                    "ORD" + System.currentTimeMillis(),
                    clOrdId,
                    symbol,
                    side,
                    price,
                    qty
            );

            // Step 5: Send to queue (asynchronous DB insert)
            dbQueue.offer(order);

            Thread.sleep(1000);
        }
    }
}
