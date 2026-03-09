USE SmartRestaurantDB;
GO

-- ================================================
-- Seed 120 days Daily_Stats with realistic patterns:
-- - Normal trend with weekly seasonality
-- - Spike days (đột biến tăng - events/holidays)
-- - Drop days (tụt mạnh - bad weather/incidents)
-- - Low week (tuần thấp bất thường - off-season)
-- ================================================

SET NOCOUNT ON;

PRINT 'Seeding realistic Daily_Stats (120 days)...';

;WITH n AS (
    SELECT TOP (120)
        ROW_NUMBER() OVER (ORDER BY (SELECT NULL)) - 1 AS day_offset
    FROM sys.all_objects
),
patterns AS (
    SELECT
        day_offset,
        -- Data ends YESTERDAY (not today) for proper forecasting
        CAST(DATEADD(DAY, -day_offset - 1, CAST(GETDATE() AS DATE)) AS DATE) AS stat_date,
        DATEPART(WEEKDAY, DATEADD(DAY, -day_offset - 1, GETDATE())) AS weekday,
        
        -- Base guest count: 120 + slow trend + weekly pattern
        120 
        + (day_offset / 20)  -- slow upward trend
        + CASE DATEPART(WEEKDAY, DATEADD(DAY, -day_offset - 1, GETDATE()))
            WHEN 1 THEN 28   -- Sunday peak
            WHEN 7 THEN 22   -- Saturday peak
            WHEN 6 THEN 12   -- Friday
            WHEN 5 THEN 5    -- Thursday
            ELSE 0           -- Weekday flat
          END
        AS base_guests,
        
        -- Identify special days (aligned with realistic calendar dates)
        -- Current date: March 3, 2026 → Data ends March 2, 2026
        CASE
            -- SPIKE: Tết 2026 (Jan 29-Feb 1 = days 30-33 ago)
            WHEN day_offset BETWEEN 30 AND 33 THEN 'TET'
            -- SPIKE: Valentine's (Feb 14 = day 16 ago)
            WHEN day_offset BETWEEN 15 AND 17 THEN 'VALENTINE'
            -- SPIKE: Event (day 45-47)
            WHEN day_offset BETWEEN 45 AND 47 THEN 'EVENT'
            
            -- DROP: Storm (day 22)
            WHEN day_offset IN (22) THEN 'STORM'
            -- DROP: Flood (days 65-66)
            WHEN day_offset BETWEEN 65 AND 66 THEN 'FLOOD'
            -- DROP: Power outage (days 85-86)
            WHEN day_offset BETWEEN 85 AND 86 THEN 'POWER_OUT'
            
            -- LOW WEEK: Off-season (days 95-101)
            WHEN day_offset BETWEEN 95 AND 101 THEN 'OFF_SEASON'
            
            ELSE 'NORMAL'
        END AS pattern_type
    FROM n
),
final_data AS (
    SELECT
        stat_date,
        CAST(
            CASE
                -- SPIKE patterns: +60 to +100 guests
                WHEN pattern_type = 'TET' THEN base_guests + 85 + (day_offset % 3) * 5
                WHEN pattern_type = 'VALENTINE' THEN base_guests + 70 + (day_offset % 2) * 8
                WHEN pattern_type = 'EVENT' THEN base_guests + 62 + (day_offset % 3) * 4
                
                -- DROP patterns: -40 to -70 guests
                WHEN pattern_type = 'STORM' THEN base_guests - 68
                WHEN pattern_type = 'FLOOD' THEN base_guests - 52 - (day_offset % 2) * 6
                WHEN pattern_type = 'POWER_OUT' THEN base_guests - 45 - (day_offset % 2) * 5
                
                -- LOW WEEK: -20 to -30 guests consistently
                WHEN pattern_type = 'OFF_SEASON' THEN base_guests - 26 + (day_offset % 4)
                
                -- NORMAL: add small random noise
                ELSE base_guests + (day_offset % 7) - 3
            END
            AS INT
        ) AS guest_count,
        
        -- Revenue = guests * (avg_spend + variance)
        CAST(
            CASE
                WHEN pattern_type = 'TET' THEN 
                    (base_guests + 85 + (day_offset % 3) * 5) * 850000
                WHEN pattern_type = 'VALENTINE' THEN 
                    (base_guests + 70 + (day_offset % 2) * 8) * 920000
                WHEN pattern_type = 'EVENT' THEN 
                    (base_guests + 62 + (day_offset % 3) * 4) * 780000
                WHEN pattern_type = 'STORM' THEN 
                    (base_guests - 68) * 620000
                WHEN pattern_type = 'FLOOD' THEN 
                    (base_guests - 52 - (day_offset % 2) * 6) * 650000
                WHEN pattern_type = 'POWER_OUT' THEN 
                    (base_guests - 45 - (day_offset % 2) * 5) * 580000
                WHEN pattern_type = 'OFF_SEASON' THEN 
                    (base_guests - 26 + (day_offset % 4)) * 680000
                ELSE 
                    (base_guests + (day_offset % 7) - 3) * (720000 + (day_offset % 5) * 15000)
            END
            AS DECIMAL(14,2)
        ) AS total_revenue,
        
        -- Peak flag: weekends + event days
        CAST(
            CASE
                WHEN weekday IN (1,7) THEN 1
                WHEN pattern_type IN ('TET', 'VALENTINE', 'EVENT') THEN 1
                ELSE 0
            END AS BIT
        ) AS peak_flag,
        
        pattern_type
    FROM patterns
)
MERGE Daily_Stats AS target
USING final_data AS src
ON target.stat_date = src.stat_date
WHEN MATCHED THEN
    UPDATE SET
        target.guest_count = src.guest_count,
        target.total_revenue = src.total_revenue,
        target.peak_flag = src.peak_flag
WHEN NOT MATCHED THEN
    INSERT (stat_date, guest_count, total_revenue, peak_flag)
    VALUES (src.stat_date, src.guest_count, src.total_revenue, src.peak_flag);

PRINT 'Seeded 120 days successfully!';
PRINT '';

-- Show statistics
SELECT 
    COUNT(*) AS total_days,
    MIN(stat_date) AS earliest_date,
    MAX(stat_date) AS latest_date,
    AVG(guest_count) AS avg_guests,
    MIN(guest_count) AS min_guests,
    MAX(guest_count) AS max_guests,
    AVG(total_revenue) AS avg_revenue
FROM Daily_Stats;

PRINT '';
PRINT 'Sample anomalies:';

-- Show spike days
SELECT TOP 5 stat_date, guest_count, total_revenue, 'SPIKE' AS pattern
FROM Daily_Stats
ORDER BY guest_count DESC;

-- Show drop days
SELECT TOP 5 stat_date, guest_count, total_revenue, 'DROP' AS pattern
FROM Daily_Stats
ORDER BY guest_count ASC;

GO
