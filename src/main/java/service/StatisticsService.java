package service;

import dao.CustomerDAO;
import dao.DailyStatsDAO;
import dao.OrderDAO;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import model.Customers;
import model.DailyStats;
import model.Orders;

public class StatisticsService {

    private final DailyStatsDAO dailyStatsDAO;
    private final OrderDAO orderDAO;
    private final CustomerDAO customerDAO;

    public StatisticsService() {
        this.dailyStatsDAO = new DailyStatsDAO();
        this.orderDAO = new OrderDAO();
        this.customerDAO = new CustomerDAO();
    }

    public Map<String, Object> getMonthlyStatistics(int year, int month) {
        Map<String, Object> result = new HashMap<>();

        try {
            LocalDate monthStart = LocalDate.of(year, month, 1);
            LocalDate monthEnd = monthStart.plusMonths(1).minusDays(1);

            Date statsStart = Date.from(monthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date statsEnd = Date.from(monthEnd.atStartOfDay(ZoneId.systemDefault()).toInstant());

            Date startInclusive = Date.from(monthStart.atStartOfDay(ZoneId.systemDefault()).toInstant());
            Date endExclusive = Date.from(monthStart.plusMonths(1).atStartOfDay(ZoneId.systemDefault()).toInstant());

            List<DailyStats> dailyStats = dailyStatsDAO.findByDateRange(statsStart, statsEnd);
            List<Orders> orders = orderDAO.findByOrderTimeRange(startInclusive, endExclusive);
            List<Customers> customers = customerDAO.findByCreatedAtRange(startInclusive, endExclusive);

            Map<LocalDate, Integer> orderCountMap = new HashMap<>();
            for (Orders order : orders) {
                if (order.getOrderTime() == null) {
                    continue;
                }
                LocalDate day = toLocalDate(order.getOrderTime());
                orderCountMap.put(day, orderCountMap.getOrDefault(day, 0) + 1);
            }

            Map<LocalDate, Integer> newCustomerMap = new HashMap<>();
            for (Customers customer : customers) {
                if (customer.getCreatedAt() == null) {
                    continue;
                }
                LocalDate day = toLocalDate(customer.getCreatedAt());
                newCustomerMap.put(day, newCustomerMap.getOrDefault(day, 0) + 1);
            }

            BigDecimal totalRevenue = BigDecimal.ZERO;
            int totalGuests = 0;
            int totalOrders = 0;
            int totalNewCustomers = 0;

            List<String> labels = new ArrayList<>();
            List<Double> revenueSeries = new ArrayList<>();
            List<Integer> guestSeries = new ArrayList<>();
            List<Integer> orderSeries = new ArrayList<>();
            List<Integer> newCustomerSeries = new ArrayList<>();
            List<Map<String, Object>> dailyRows = new ArrayList<>();

            Map<LocalDate, DailyStats> statsByDate = new HashMap<>();
            for (DailyStats row : dailyStats) {
                if (row.getStatDate() == null) {
                    continue;
                }
                LocalDate day = toLocalDate(row.getStatDate());
                statsByDate.put(day, row);
            }

            LocalDate cursor = monthStart;
            while (!cursor.isAfter(monthEnd)) {
                DailyStats stat = statsByDate.get(cursor);

                int guests = stat != null && stat.getGuestCount() != null ? stat.getGuestCount() : 0;
                BigDecimal revenue = stat != null && stat.getTotalRevenue() != null ? stat.getTotalRevenue() : BigDecimal.ZERO;
                int ordersCount = orderCountMap.getOrDefault(cursor, 0);
                int newCustomers = newCustomerMap.getOrDefault(cursor, 0);

                totalGuests += guests;
                totalRevenue = totalRevenue.add(revenue);
                totalOrders += ordersCount;
                totalNewCustomers += newCustomers;

                labels.add(String.valueOf(cursor.getDayOfMonth()));
                revenueSeries.add(revenue.doubleValue());
                guestSeries.add(guests);
                orderSeries.add(ordersCount);
                newCustomerSeries.add(newCustomers);

                Map<String, Object> row = new HashMap<>();
                row.put("date", cursor.toString());
                row.put("revenue", revenue);
                row.put("guests", guests);
                row.put("orders", ordersCount);
                row.put("newCustomers", newCustomers);
                dailyRows.add(row);

                cursor = cursor.plusDays(1);
            }

            Map<String, Object> summary = new HashMap<>();
            summary.put("totalRevenue", totalRevenue);
            summary.put("totalGuests", totalGuests);
            summary.put("totalOrders", totalOrders);
            summary.put("totalNewCustomers", totalNewCustomers);
            summary.put("averageRevenue", dailyRows.isEmpty() ? BigDecimal.ZERO : totalRevenue.divide(BigDecimal.valueOf(dailyRows.size()), 2, java.math.RoundingMode.HALF_UP));
            summary.put("averageGuests", dailyRows.isEmpty() ? 0 : (int) Math.round((double) totalGuests / dailyRows.size()));

            result.put("success", true);
            result.put("year", year);
            result.put("month", month);
            result.put("summary", summary);
            result.put("labels", labels);
            result.put("revenueSeries", revenueSeries);
            result.put("guestSeries", guestSeries);
            result.put("orderSeries", orderSeries);
            result.put("newCustomerSeries", newCustomerSeries);
            result.put("dailyRows", dailyRows);
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi lấy thống kê theo tháng: " + e.getMessage());
        }

        return result;
    }

    private LocalDate toLocalDate(Date value) {
        return Instant.ofEpochMilli(value.getTime())
                .atZone(ZoneId.systemDefault())
                .toLocalDate();
    }
}
