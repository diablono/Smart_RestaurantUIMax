package service;

import dao.DailyStatsDAO;
import dao.OrderDAO;
import dao.PredictionsDAO;
import java.text.SimpleDateFormat;
import model.DailyStats;
import model.Predictions;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ForecastingService - Business logic layer for predictions
 * 
 * Responsibilities:
 * 1. Determine data availability and select appropriate forecasting level
 * 2. Coordinate DAO queries to retrieve training data
 * 3. Execute forecasting algorithms
 * 4. Store predictions in database
 * 5. Format results for frontend (hide internal level details)
 */
public class ForecastingService {

    private static final int MIN_FORECAST_POINTS = 7;
    private static final double DENSITY_SOFT_THRESHOLD = 0.85;
    private static final double DENSITY_HARD_THRESHOLD = 0.70;
    private static final int TARGET_LOOKBACK_YEARS = 3;
    private static final int TARGET_RECENT_POINTS = 8;
    private static final int TARGET_PRIMARY_MIN_POINTS = 3;
    private static final int TARGET_RECENT_MIN_POINTS = 2;
    private static final int TARGET_MONTH_MIN_POINTS = 2;
    private static final double REALTIME_CONFIDENCE_MAX_PENALTY = 10.0;
    private static final double REALTIME_CONFIDENCE_MIN_PENALTY = 2.0;
    
    private DailyStatsDAO dailyStatsDAO;
    private OrderDAO orderDAO;
    private PredictionsDAO predictionsDAO;
    
    public ForecastingService() {
        this.dailyStatsDAO = new DailyStatsDAO();
        this.orderDAO = new OrderDAO();
        this.predictionsDAO = new PredictionsDAO();
    }
    
    /**
     * Get actual historical data for comparison
     * Returns guest count and revenue for the past N days
     */
    public Map<String, Object> getActualData(int daysBack) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Calendar cal = Calendar.getInstance();
            Date endDate = cal.getTime();
            cal.add(Calendar.DAY_OF_MONTH, -daysBack);
            Date startDate = cal.getTime();
            
            List<DailyStats> stats = dailyStatsDAO.findByDateRange(startDate, endDate);
            List<Map<String, Object>> actualData = new ArrayList<>();
            
            for (DailyStats stat : stats) {
                Map<String, Object> dataMap = new HashMap<>();
                dataMap.put("date", stat.getStatDate());
                dataMap.put("guestCount", stat.getGuestCount());
                dataMap.put("revenue", stat.getTotalRevenue());
                dataMap.put("peakFlag", stat.getPeakFlag());
                actualData.add(dataMap);
            }
            
            result.put("success", true);
            result.put("actualData", actualData);
            result.put("count", actualData.size());
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi lấy dữ liệu thực tế: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Check if there's enough historical data for forecasting
     */
    public Map<String, Object> checkDataAvailability() {
        Map<String, Object> result = new HashMap<>();
        
        try {
            long dataPoints = dailyStatsDAO.getTotalDataPoints();
            Date[] dateRange = dailyStatsDAO.getDataDateRange();
            DataProfile profile = buildDataProfile(dateRange, dataPoints);
            
            result.put("success", true);
            result.put("totalDataPoints", dataPoints);
            result.put("earliestDate", dateRange[0]);
            result.put("latestDate", dateRange[1]);
            result.put("canForecast", profile.canForecast);
            result.put("coverageDays", profile.coverageDays);
            result.put("actualPoints", profile.actualPoints);
            result.put("density", profile.density);
            result.put("daysCovered", profile.coverageDays); // Backward compatibility key
            result.put("isSparse", profile.isSparse);
            result.put("forecastingLevel", profile.selectedLevel);
            result.put("forecastingMethod", ForecastingUtil.getLevelDescription(profile.selectedLevel));

            RealtimeDailySnapshot realtimeSnapshot = buildRealtimeTodaySnapshot();
            result.put("latestDateInDailyStats", dateRange[1]);
            result.put("effectiveLatestDate", realtimeSnapshot.cutoffDate);
            result.put("realtimeAugmented", true);
            result.put("dataCutoffTime", realtimeSnapshot.cutoffDate);
            result.put("todaySource", "orders");

            if (!profile.canForecast) {
                result.put("warning", "Insufficient data points. Need at least " + MIN_FORECAST_POINTS + " days of actual data.");
            } else if (profile.density < DENSITY_HARD_THRESHOLD) {
                result.put("warning", "Dataset density is low (<0.70). Forecast level is downgraded to avoid unstable seasonal models.");
            } else if (profile.density < DENSITY_SOFT_THRESHOLD) {
                result.put("warning", "Dataset density is moderate (<0.85). Forecast level is conservatively capped.");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi kiểm tra dữ liệu: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Forecast guest count for next N days
     * Returns array of predictions with confidence scores (hidden from frontend)
     */
    public Map<String, Object> forecastGuestCount(int daysAhead) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // Get historical data
            Date[] dateRange = dailyStatsDAO.getDataDateRange();
            long totalDataPoints = dailyStatsDAO.getTotalDataPoints();
            DataProfile profile = buildDataProfile(dateRange, totalDataPoints);
            if (!profile.canForecast) {
                result.put("success", false);
                result.put("error", "Không đủ dữ liệu lịch sử để dự báo");
                return result;
            }

            // Get recent data based on available history
            List<DailyStats> stats = getTrainingData(profile.actualPoints);
            List<Double> guestCounts = new ArrayList<>();
            List<Integer> daysOfWeek = new ArrayList<>();
            
            for (DailyStats stat : stats) {
                if (stat.getGuestCount() != null) {
                    guestCounts.add((double) stat.getGuestCount());
                    
                    Calendar cal = Calendar.getInstance();
                    cal.setTime(stat.getStatDate());
                    daysOfWeek.add(cal.get(Calendar.DAY_OF_WEEK));
                }
            }

            RealtimeAugmentation augmentation = augmentWithRealtimeTodayData(stats, guestCounts, daysOfWeek, true);
            double realtimeConfidencePenalty = computeRealtimeConfidencePenalty(augmentation);
            double dayProgress = computeDayProgress(augmentation.cutoffDate);
            
            if (guestCounts.isEmpty()) {
                result.put("success", false);
                result.put("error", "Không có dữ liệu khách hàng hợp lệ");
                return result;
            }
            
            // Select forecasting level
            int selectedLevel = profile.selectedLevel;
            
            // Generate forecasts for each day
            List<Map<String, Object>> forecasts = new ArrayList<>();
            Calendar forecastDate = Calendar.getInstance();
            forecastDate.add(Calendar.DAY_OF_MONTH, 1);
            
            for (int i = 0; i < daysAhead; i++) {
                Calendar targetDate = (Calendar) forecastDate.clone();
                targetDate.add(Calendar.DAY_OF_MONTH, i);

                List<Double> simulatedValues = new ArrayList<>(guestCounts);
                List<Integer> simulatedDaysOfWeek = new ArrayList<>(daysOfWeek);
                ForecastingUtil.PredictionResult prediction = null;

                for (int step = 0; step <= i; step++) {
                    Calendar stepDate = (Calendar) forecastDate.clone();
                    stepDate.add(Calendar.DAY_OF_MONTH, step);

                    prediction = runForecast(selectedLevel, simulatedValues, simulatedDaysOfWeek,
                                            stepDate.get(Calendar.DAY_OF_WEEK));

                    if (prediction == null) {
                        break;
                    }

                    if (step < i) {
                        simulatedValues.add(normalizePredictionValue(prediction.value));
                        simulatedDaysOfWeek.add(stepDate.get(Calendar.DAY_OF_WEEK));
                    }
                }

                if (prediction == null) {
                    continue;
                }
                
                Map<String, Object> forecastMap = new HashMap<>();
                forecastMap.put("date", targetDate.getTime());
                forecastMap.put("predictedGuests", Math.round(normalizePredictionValue(prediction.value)));
                forecastMap.put("confidence", Math.round(adjustConfidenceForRealtime(prediction.confidence, realtimeConfidencePenalty)));
                forecastMap.put("method", prediction.method);
                
                forecasts.add(forecastMap);
                
                // Save to database
                try {
                    savePrediction(targetDate.getTime(), (int) Math.round(normalizePredictionValue(prediction.value)), 
                                   null, prediction.method);
                } catch (Exception e) {
                    // Log error but continue
                }
            }
            
            result.put("success", true);
            result.put("forecasts", forecasts);
            result.put("metric", "Dự báo số khách");
            result.put("dataPoints", profile.actualPoints);
            result.put("coverageDays", profile.coverageDays);
            result.put("density", profile.density);
            result.put("forecastingLevel", selectedLevel);
            result.put("includesToday", augmentation.includesToday);
            result.put("provisionalData", augmentation.realtimeAugmented);
            result.put("dataCutoffTime", augmentation.cutoffDate);
            result.put("todaySource", augmentation.source);
            result.put("todayGuestSignal", augmentation.todayOrderCount);
            result.put("dayProgress", roundToTwoDecimals(dayProgress));
            result.put("realtimeConfidencePenalty", roundToTwoDecimals(realtimeConfidencePenalty));
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi dự báo khách hàng: " + e.getMessage());
        }
        
        return result;
    }

    /**
     * Forecast guest count for a specific target date.
     * Fallback order is fixed:
     * 1) Same weekday in prior years
     * 2) Most recent same-weekday points
     * 3) Month/year context
     */
    public Map<String, Object> forecastGuestByDate(Date targetDate) {
        Map<String, Object> result = new HashMap<>();

        try {
            Date normalizedTarget = normalizeToDate(targetDate);
            Date normalizedToday = normalizeToDate(new Date());

            if (normalizedTarget == null) {
                result.put("success", false);
                result.put("error", "Ngày mục tiêu không hợp lệ");
                return result;
            }

            if (!normalizedTarget.after(normalizedToday)) {
                result.put("success", false);
                result.put("error", "Ngày mục tiêu phải ở tương lai");
                return result;
            }

            List<DailyStats> sameWeekdayHistoryStats =
                    dailyStatsDAO.findSameWeekdayHistory(normalizedTarget, TARGET_LOOKBACK_YEARS);
            List<DailyStats> recentSameWeekdayStats =
                    dailyStatsDAO.findRecentSameWeekday(normalizedTarget, TARGET_RECENT_POINTS);
            List<DailyStats> monthYearContextStats =
                    dailyStatsDAO.findMonthYearContext(normalizedTarget, TARGET_LOOKBACK_YEARS);

            List<Double> sameWeekdayHistory = extractGuestValues(sameWeekdayHistoryStats);
            List<Double> recentSameWeekday = extractGuestValues(recentSameWeekdayStats);
            List<Double> monthYearContext = extractGuestValues(monthYearContextStats);

            String selectedSource = selectTargetDateSource(sameWeekdayHistory, recentSameWeekday, monthYearContext);
            if (selectedSource == null) {
                result.put("success", false);
                result.put("error", "Không đủ dữ liệu để dự báo theo ngày mục tiêu");
                result.put("sourceBreakdown", buildSourceBreakdown(sameWeekdayHistory, recentSameWeekday, monthYearContext));
                return result;
            }

            String method;
            String fallbackUsed;
            List<Double> confidenceValues;
            double predictedValue;

            if ("sameWeekdayHistory".equals(selectedSource)) {
                double historicalEstimate = weightedAverageDescendingRecency(sameWeekdayHistory);
                if (!recentSameWeekday.isEmpty()) {
                    double recentEstimate = weightedAverageDescendingRecency(recentSameWeekday);
                    // Blend yearly pattern with recent local trend for stability.
                    predictedValue = (historicalEstimate * 0.75) + (recentEstimate * 0.25);
                } else {
                    predictedValue = historicalEstimate;
                }
                method = "Target-date same-weekday historical blend";
                fallbackUsed = "none";
                confidenceValues = sameWeekdayHistory;
            } else if ("recentSameWeekday".equals(selectedSource)) {
                predictedValue = weightedAverageDescendingRecency(recentSameWeekday);
                method = "Target-date recent same-weekday weighted average";
                fallbackUsed = "recent_same_weekday";
                confidenceValues = recentSameWeekday;
            } else {
                predictedValue = trimmedMean(monthYearContext);
                method = "Target-date month-year context average";
                fallbackUsed = "month_year_context";
                confidenceValues = monthYearContext;
            }

            predictedValue = normalizePredictionValue(predictedValue);
            int predictedGuests = (int) Math.round(predictedValue);
            double confidence = estimateTargetDateConfidence(selectedSource, confidenceValues.size(), confidenceValues);

            String methodToStore = method + ("none".equals(fallbackUsed) ? "" : " | fallback=" + fallbackUsed);
            savePrediction(normalizedTarget, predictedGuests, null, methodToStore);

            Map<String, Object> forecast = new HashMap<>();
            forecast.put("date", normalizedTarget);
            forecast.put("predictedGuests", predictedGuests);
            forecast.put("confidence", Math.round(confidence));
            forecast.put("method", method);
            forecast.put("fallbackUsed", fallbackUsed);

            result.put("success", true);
            result.put("metric", "Dự báo số khách theo ngày mục tiêu");
            result.put("targetDate", normalizedTarget);
            result.put("selectedSource", selectedSource);
            result.put("sourceBreakdown", buildSourceBreakdown(sameWeekdayHistory, recentSameWeekday, monthYearContext));
            result.put("dataPointsUsed", confidenceValues.size());
            result.put("forecast", forecast);

        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi dự báo theo ngày mục tiêu: " + e.getMessage());
        }

        return result;
    }
    
    /**
     * Forecast revenue for next N days
     */
    public Map<String, Object> forecastRevenue(int daysAhead) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // Get historical data
            Date[] dateRange = dailyStatsDAO.getDataDateRange();
            long totalDataPoints = dailyStatsDAO.getTotalDataPoints();
            DataProfile profile = buildDataProfile(dateRange, totalDataPoints);
            if (!profile.canForecast) {
                result.put("success", false);
                result.put("error", "Không đủ dữ liệu lịch sử để dự báo");
                return result;
            }

            // Get recent data
            List<DailyStats> stats = getTrainingData(profile.actualPoints);
            List<Double> revenues = new ArrayList<>();
            List<Integer> daysOfWeek = new ArrayList<>();
            
            for (DailyStats stat : stats) {
                if (stat.getTotalRevenue() != null) {
                    revenues.add(stat.getTotalRevenue().doubleValue());
                    
                    Calendar cal = Calendar.getInstance();
                    cal.setTime(stat.getStatDate());
                    daysOfWeek.add(cal.get(Calendar.DAY_OF_WEEK));
                }
            }

            RealtimeAugmentation augmentation = augmentWithRealtimeTodayData(stats, revenues, daysOfWeek, false);
            double realtimeConfidencePenalty = computeRealtimeConfidencePenalty(augmentation);
            double dayProgress = computeDayProgress(augmentation.cutoffDate);
            
            if (revenues.isEmpty()) {
                result.put("success", false);
                result.put("error", "Không có dữ liệu doanh thu hợp lệ");
                return result;
            }
            
            // Select forecasting level
            int selectedLevel = profile.selectedLevel;
            
            // Generate forecasts
            List<Map<String, Object>> forecasts = new ArrayList<>();
            Calendar forecastDate = Calendar.getInstance();
            forecastDate.add(Calendar.DAY_OF_MONTH, 1);
            
            for (int i = 0; i < daysAhead; i++) {
                Calendar targetDate = (Calendar) forecastDate.clone();
                targetDate.add(Calendar.DAY_OF_MONTH, i);

                List<Double> simulatedValues = new ArrayList<>(revenues);
                List<Integer> simulatedDaysOfWeek = new ArrayList<>(daysOfWeek);
                ForecastingUtil.PredictionResult prediction = null;

                for (int step = 0; step <= i; step++) {
                    Calendar stepDate = (Calendar) forecastDate.clone();
                    stepDate.add(Calendar.DAY_OF_MONTH, step);

                    prediction = runForecast(selectedLevel, simulatedValues, simulatedDaysOfWeek,
                                            stepDate.get(Calendar.DAY_OF_WEEK));

                    if (prediction == null) {
                        break;
                    }

                    if (step < i) {
                        simulatedValues.add(normalizePredictionValue(prediction.value));
                        simulatedDaysOfWeek.add(stepDate.get(Calendar.DAY_OF_WEEK));
                    }
                }

                if (prediction == null) {
                    continue;
                }
                
                Map<String, Object> forecastMap = new HashMap<>();
                forecastMap.put("date", targetDate.getTime());
                forecastMap.put("predictedRevenue", Math.round(normalizePredictionValue(prediction.value) * 100) / 100.0);
                forecastMap.put("confidence", Math.round(adjustConfidenceForRealtime(prediction.confidence, realtimeConfidencePenalty)));
                forecastMap.put("method", prediction.method);
                
                forecasts.add(forecastMap);
                
                // Save to database
                try {
                    savePrediction(targetDate.getTime(), null,
                                   BigDecimal.valueOf(normalizePredictionValue(prediction.value)), prediction.method);
                } catch (Exception e) {
                    // Log error but continue
                }
            }
            
            result.put("success", true);
            result.put("forecasts", forecasts);
            result.put("metric", "Dự báo doanh thu");
            result.put("dataPoints", profile.actualPoints);
            result.put("coverageDays", profile.coverageDays);
            result.put("density", profile.density);
            result.put("forecastingLevel", selectedLevel);
            result.put("includesToday", augmentation.includesToday);
            result.put("provisionalData", augmentation.realtimeAugmented);
            result.put("dataCutoffTime", augmentation.cutoffDate);
            result.put("todaySource", augmentation.source);
            result.put("todayRevenueSignal", Math.round(augmentation.todayRevenue * 100.0) / 100.0);
            result.put("dayProgress", roundToTwoDecimals(dayProgress));
            result.put("realtimeConfidencePenalty", roundToTwoDecimals(realtimeConfidencePenalty));
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi dự báo doanh thu: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Get latest predictions (7-day forecast)
     * Frontend displays these with prettified names (hides method details)
     */
    public Map<String, Object> getLatestPredictions(int days) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            List<Predictions> predictions = predictionsDAO.getLatestPredictionsForNextDays(days);
            
            if (predictions.isEmpty()) {
                result.put("success", false);
                result.put("error", "Chưa có dự báo");
                return result;
            }
            
            List<Map<String, Object>> formattedPredictions = new ArrayList<>();
            
            for (Predictions pred : predictions) {
                Map<String, Object> map = new HashMap<>();
                map.put("date", pred.getPredictionDate());
                map.put("guestCount", pred.getPredictedGuestCount());
                map.put("revenue", pred.getPredictedRevenue());
                // Note: method stored in DB but not shown to frontend
                formattedPredictions.add(map);
            }
            
            result.put("success", true);
            result.put("predictions", formattedPredictions);
            result.put("count", formattedPredictions.size());
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi lấy dự báo: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Get training data based on available history
     * Determines lookback window based on data availability
     */
    private List<DailyStats> getTrainingData(int daysCovered) {
        List<DailyStats> stats;
        
        // Limit to reasonable lookback periods
        if (daysCovered <= 30) {
            stats = dailyStatsDAO.findRecentDays(daysCovered);
        } else if (daysCovered <= 90) {
            stats = dailyStatsDAO.findRecentDays(90);
        } else if (daysCovered <= 180) {
            stats = dailyStatsDAO.findRecentDays(180);
        } else if (daysCovered <= 365) {
            stats = dailyStatsDAO.findRecentDays(365);
        } else {
            // For ≥2 years, use last 730 days to keep computation reasonable
            stats = dailyStatsDAO.findRecentDays(730);
        }
        
        return stats;
    }

    private ForecastingUtil.PredictionResult runForecast(int selectedLevel, List<Double> values,
                                                         List<Integer> daysOfWeek, int targetDayOfWeek) {
        switch (selectedLevel) {
            case 1:
                return ForecastingUtil.forecastLevel1_SimpleMA(values, 7);
            case 2:
                return ForecastingUtil.forecastLevel2_SeasonalMA(values, daysOfWeek, targetDayOfWeek);
            case 3:
                return ForecastingUtil.forecastLevel3_HoltWinters(values, 7);
            case 4:
                return ForecastingUtil.forecastLevel4_SARIMA(values);
            case 5:
            default:
                return ForecastingUtil.forecastLevel5_LSTMHybrid(values);
        }
    }

    private double normalizePredictionValue(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0;
        }
        return Math.max(0, value);
    }

    private double adjustConfidenceForRealtime(double originalConfidence, double realtimePenalty) {
        if (realtimePenalty <= 0) {
            return clamp(originalConfidence, 0, 100);
        }
        return clamp(originalConfidence - realtimePenalty, 0, 100);
    }

    private double computeRealtimeConfidencePenalty(RealtimeAugmentation augmentation) {
        if (augmentation == null || !augmentation.realtimeAugmented) {
            return 0;
        }

        double dayProgress = computeDayProgress(augmentation.cutoffDate);
        double penaltyRange = REALTIME_CONFIDENCE_MAX_PENALTY - REALTIME_CONFIDENCE_MIN_PENALTY;
        double dynamicPenalty = REALTIME_CONFIDENCE_MAX_PENALTY - (penaltyRange * dayProgress);

        return clamp(dynamicPenalty, REALTIME_CONFIDENCE_MIN_PENALTY, REALTIME_CONFIDENCE_MAX_PENALTY);
    }

    private double computeDayProgress(Date cutoffDate) {
        Date effectiveCutoff = cutoffDate == null ? new Date() : cutoffDate;
        Date startOfDay = getStartOfDay(effectiveCutoff);

        long elapsedMillis = Math.max(0L, effectiveCutoff.getTime() - startOfDay.getTime());
        double elapsedSeconds = elapsedMillis / 1000.0;
        double dayProgress = elapsedSeconds / 86400.0;

        return clamp(dayProgress, 0, 1);
    }

    private double roundToTwoDecimals(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private Date normalizeToDate(Date date) {
        if (date == null) {
            return null;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private List<Double> extractGuestValues(List<DailyStats> stats) {
        List<Double> values = new ArrayList<>();
        if (stats == null) {
            return values;
        }
        for (DailyStats stat : stats) {
            if (stat != null && stat.getGuestCount() != null) {
                values.add(stat.getGuestCount().doubleValue());
            }
        }
        return values;
    }

    private String selectTargetDateSource(List<Double> sameWeekdayHistory,
                                          List<Double> recentSameWeekday,
                                          List<Double> monthYearContext) {
        if (sameWeekdayHistory.size() >= TARGET_PRIMARY_MIN_POINTS) {
            return "sameWeekdayHistory";
        }
        if (recentSameWeekday.size() >= TARGET_RECENT_MIN_POINTS) {
            return "recentSameWeekday";
        }
        if (monthYearContext.size() >= TARGET_MONTH_MIN_POINTS) {
            return "monthYearContext";
        }
        if (!sameWeekdayHistory.isEmpty()) {
            return "sameWeekdayHistory";
        }
        if (!recentSameWeekday.isEmpty()) {
            return "recentSameWeekday";
        }
        if (!monthYearContext.isEmpty()) {
            return "monthYearContext";
        }
        return null;
    }

    private Map<String, Object> buildSourceBreakdown(List<Double> sameWeekdayHistory,
                                                     List<Double> recentSameWeekday,
                                                     List<Double> monthYearContext) {
        Map<String, Object> breakdown = new HashMap<>();
        breakdown.put("sameWeekdayHistory", sameWeekdayHistory.size());
        breakdown.put("recentSameWeekday", recentSameWeekday.size());
        breakdown.put("monthYearContext", monthYearContext.size());
        return breakdown;
    }

    private double weightedAverageDescendingRecency(List<Double> valuesDesc) {
        if (valuesDesc == null || valuesDesc.isEmpty()) {
            return 0;
        }

        // Incoming data is sorted DESC by date, so larger weight for earlier indices.
        double weightedSum = 0;
        double totalWeight = 0;
        int n = valuesDesc.size();

        for (int i = 0; i < n; i++) {
            double weight = n - i;
            weightedSum += valuesDesc.get(i) * weight;
            totalWeight += weight;
        }

        return totalWeight == 0 ? 0 : weightedSum / totalWeight;
    }

    private double trimmedMean(List<Double> values) {
        if (values == null || values.isEmpty()) {
            return 0;
        }
        if (values.size() < 4) {
            return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        }

        List<Double> sorted = new ArrayList<>(values);
        Collections.sort(sorted);
        int trim = Math.max(1, (int) Math.floor(sorted.size() * 0.1));
        int from = trim;
        int to = sorted.size() - trim;
        if (from >= to) {
            return sorted.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        }
        return sorted.subList(from, to).stream().mapToDouble(Double::doubleValue).average().orElse(0);
    }

    private double estimateTargetDateConfidence(String selectedSource, int points, List<Double> values) {
        double base;
        if ("sameWeekdayHistory".equals(selectedSource)) {
            base = 78;
        } else if ("recentSameWeekday".equals(selectedSource)) {
            base = 68;
        } else {
            base = 58;
        }

        double pointsBoost = Math.min(10.0, points * 1.5);
        double cv = computeCoefficientOfVariation(values);
        double volatilityPenalty = cv > 0.6 ? 12 : (cv > 0.4 ? 8 : (cv > 0.25 ? 4 : 0));

        return clamp(base + pointsBoost - volatilityPenalty, 45, 92);
    }

    private double computeCoefficientOfVariation(List<Double> values) {
        if (values == null || values.size() < 2) {
            return 0;
        }
        double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        if (mean == 0) {
            return 0;
        }

        double variance = 0;
        for (Double value : values) {
            double diff = value - mean;
            variance += diff * diff;
        }
        variance /= values.size();
        double stdDev = Math.sqrt(variance);
        return stdDev / Math.abs(mean);
    }

    private double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    private RealtimeDailySnapshot buildRealtimeTodaySnapshot() {
        Date now = new Date();
        Date startOfToday = getStartOfDay(now);

        long todayOrders = orderDAO.countActiveOrdersByTimeRange(startOfToday, now);
        double todayRevenue = orderDAO.getRevenueByTimeRange(startOfToday, now);

        return new RealtimeDailySnapshot(normalizeToDate(now), now, todayOrders, todayRevenue, true, "orders");
    }

    private RealtimeAugmentation augmentWithRealtimeTodayData(List<DailyStats> stats,
                                                              List<Double> values,
                                                              List<Integer> daysOfWeek,
                                                              boolean guestMetric) {
        RealtimeDailySnapshot snapshot = buildRealtimeTodaySnapshot();
        Date today = snapshot.date;
        double realtimeValue = guestMetric ? snapshot.orderCount : snapshot.revenue;

        boolean hasTodayMetric = hasTodayDataPoint(stats, today, guestMetric);
        if (hasTodayMetric && !values.isEmpty()) {
            int lastIndex = values.size() - 1;
            values.set(lastIndex, normalizePredictionValue(realtimeValue));
            if (lastIndex < daysOfWeek.size()) {
                daysOfWeek.set(lastIndex, getDayOfWeek(today));
            }
        } else {
            values.add(normalizePredictionValue(realtimeValue));
            daysOfWeek.add(getDayOfWeek(today));
        }

        return new RealtimeAugmentation(true, snapshot.cutoffDate, true, snapshot.source,
                                        snapshot.orderCount, snapshot.revenue);
    }

    private boolean hasTodayDataPoint(List<DailyStats> stats, Date today, boolean guestMetric) {
        if (stats == null || stats.isEmpty()) {
            return false;
        }

        for (DailyStats stat : stats) {
            if (stat == null || stat.getStatDate() == null) {
                continue;
            }

            if (!normalizeToDate(stat.getStatDate()).equals(today)) {
                continue;
            }

            if (guestMetric && stat.getGuestCount() == null) {
                continue;
            }
            if (!guestMetric && stat.getTotalRevenue() == null) {
                continue;
            }

            return true;
        }

        return false;
    }

    private int getDayOfWeek(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        return cal.get(Calendar.DAY_OF_WEEK);
    }

    private Date getStartOfDay(Date date) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private static class RealtimeDailySnapshot {
        private final Date date;
        private final Date cutoffDate;
        private final long orderCount;
        private final double revenue;
        private final String source;

        private RealtimeDailySnapshot(Date date, Date cutoffDate, long orderCount, double revenue,
                                      boolean provisional, String source) {
            this.date = date;
            this.cutoffDate = cutoffDate;
            this.orderCount = orderCount;
            this.revenue = revenue;
            this.source = source;
        }
    }

    private static class RealtimeAugmentation {
        private final boolean includesToday;
        private final Date cutoffDate;
        private final boolean realtimeAugmented;
        private final String source;
        private final long todayOrderCount;
        private final double todayRevenue;

        private RealtimeAugmentation(boolean includesToday, Date cutoffDate, boolean realtimeAugmented,
                                     String source, long todayOrderCount, double todayRevenue) {
            this.includesToday = includesToday;
            this.cutoffDate = cutoffDate;
            this.realtimeAugmented = realtimeAugmented;
            this.source = source;
            this.todayOrderCount = todayOrderCount;
            this.todayRevenue = todayRevenue;
        }
    }
    
    /**
     * Save a prediction to database
     */
    private void savePrediction(Date predictionDate, Integer guestCount, 
                               BigDecimal revenue, String method) {
        try {
            Predictions pred = new Predictions();
            pred.setPredictionDate(predictionDate);
            pred.setPredictedGuestCount(guestCount);
            pred.setPredictedRevenue(revenue);
            pred.setMethod(method);
            pred.setCreatedAt(new Date());
            
            predictionsDAO.create(pred);
        } catch (Exception e) {
            // Silently fail - don't break the forecasting process
        }
    }
    
    /**
     * Calculate forecast accuracy by comparing predictions to actual values
     */
    public Map<String, Object> calculateForecastAccuracy(int daysBack) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -daysBack);
            Date startDate = cal.getTime();
            
            List<Predictions> predictions = predictionsDAO.findByDateRange(startDate, new Date());
            List<DailyStats> actualStats = dailyStatsDAO.findByDateRange(startDate, new Date());

            Map<String, DailyStats> actualByDate = new HashMap<>();
            for (DailyStats stat : actualStats) {
                if (stat.getStatDate() != null) {
                    actualByDate.put(toDateKey(stat.getStatDate()), stat);
                }
            }

            double absErrorSum = 0;
            double squaredErrorSum = 0;
            double absPercentErrorSum = 0;
            int validMapeCount = 0;
            double smapeSum = 0;
            double actualAbsSum = 0;
            int count = 0;

            for (Predictions pred : predictions) {
                if (pred.getPredictionDate() == null || pred.getPredictedGuestCount() == null) {
                    continue;
                }

                DailyStats actual = actualByDate.get(toDateKey(pred.getPredictionDate()));
                if (actual == null || actual.getGuestCount() == null) {
                    continue;
                }

                double forecast = pred.getPredictedGuestCount();
                double observed = actual.getGuestCount();
                double absError = Math.abs(forecast - observed);

                absErrorSum += absError;
                squaredErrorSum += absError * absError;
                actualAbsSum += Math.abs(observed);
                count++;

                if (observed != 0) {
                    absPercentErrorSum += (absError / Math.abs(observed));
                    validMapeCount++;
                }

                double smapeDenominator = Math.abs(forecast) + Math.abs(observed);
                if (smapeDenominator > 0) {
                    smapeSum += (2.0 * absError / smapeDenominator);
                }
            }

            if (count == 0) {
                result.put("success", false);
                result.put("error", "Không đủ cặp dữ liệu dự báo-thực tế để tính metric");
                return result;
            }

            double mae = absErrorSum / count;
            double rmse = Math.sqrt(squaredErrorSum / count);
            double wape = actualAbsSum > 0 ? (absErrorSum / actualAbsSum) * 100.0 : 0;
            double smape = (smapeSum / count) * 100.0;
            Double mape = validMapeCount > 0 ? (absPercentErrorSum / validMapeCount) * 100.0 : null;

            result.put("success", true);
            // Keep legacy key for compatibility, but metrics below should be used for decision making.
            result.put("accuracy", Math.max(0, 100.0 - mae));
            result.put("mae", mae);
            result.put("rmse", rmse);
            result.put("wape", wape);
            result.put("smape", smape);
            result.put("mape", mape);
            result.put("predictionsCompared", count);
            result.put("recommendedPrimaryMetrics", List.of("wape", "rmse"));
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi tính toán độ chính xác: " + e.getMessage());
        }
        
        return result;
    }
    
    /**
     * Clean up old predictions (older than threshold)
     */
    public Map<String, Object> cleanupOldPredictions(int daysThreshold) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Calendar cal = Calendar.getInstance();
            cal.add(Calendar.DAY_OF_MONTH, -daysThreshold);
            Date threshold = cal.getTime();
            
            int deleted = predictionsDAO.deleteOlderThan(threshold);
            
            result.put("success", true);
            result.put("deletedCount", deleted);
            result.put("threshold", threshold);
            
        } catch (Exception e) {
            result.put("success", false);
            result.put("error", "Lỗi xóa dự báo cũ: " + e.getMessage());
        }
        
        return result;
    }

    private DataProfile buildDataProfile(Date[] dateRange, long dataPoints) {
        DataProfile profile = new DataProfile();
        profile.actualPoints = (int) Math.max(0, dataPoints);

        if (dateRange == null || dateRange.length < 2 || dateRange[0] == null || dateRange[1] == null) {
            profile.coverageDays = 0;
            profile.density = 0;
            profile.canForecast = false;
            profile.isSparse = true;
            profile.selectedLevel = 1;
            return profile;
        }

        long rawCoverage = (dateRange[1].getTime() - dateRange[0].getTime()) / (1000L * 60L * 60L * 24L);
        profile.coverageDays = (int) Math.max(1, rawCoverage + 1); // inclusive coverage
        profile.density = profile.actualPoints <= 0 ? 0 : Math.min(1.0, profile.actualPoints / (double) profile.coverageDays);
        profile.canForecast = profile.actualPoints >= MIN_FORECAST_POINTS;
        profile.isSparse = profile.density < DENSITY_SOFT_THRESHOLD;

        int levelByPoints = ForecastingUtil.selectForecastLevel(profile.actualPoints);
        int levelByCoverage = ForecastingUtil.selectForecastLevel(profile.coverageDays);
        int selectedLevel = Math.min(levelByPoints, levelByCoverage);

        if (!profile.canForecast) {
            selectedLevel = 1;
        } else if (profile.density < DENSITY_HARD_THRESHOLD) {
            selectedLevel = 1;
        } else if (profile.density < DENSITY_SOFT_THRESHOLD) {
            selectedLevel = Math.min(selectedLevel, 2);
        }

        profile.selectedLevel = Math.max(1, Math.min(5, selectedLevel));
        return profile;
    }

    private String toDateKey(Date date) {
        return new SimpleDateFormat("yyyy-MM-dd").format(date);
    }

    private static class DataProfile {
        int coverageDays;
        int actualPoints;
        double density;
        boolean canForecast;
        boolean isSparse;
        int selectedLevel;
    }
}
