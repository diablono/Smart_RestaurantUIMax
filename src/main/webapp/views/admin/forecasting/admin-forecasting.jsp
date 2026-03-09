<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi">
<head>
    <meta charset="utf-8"/>
    <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
    <title>Dự Báo Chi Tiết - Vesper</title>
    <script src="https://cdn.tailwindcss.com?plugins=forms,typography"></script>
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <link href="https://fonts.googleapis.com" rel="preconnect"/>
    <link crossorigin="" href="https://fonts.gstatic.com" rel="preconnect"/>
    <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,700;1,400&family=Inter:wght@300;400;500;600&family=Material+Icons+Round&display=swap" rel="stylesheet"/>
    <style type="text/tailwindcss">
        @layer base {
            body {
                font-family: 'Inter', sans-serif;
            }
        }
        @layer components {
            .font-display {
                font-family: 'Playfair Display', serif;
            }
            .glass-card {
                background: rgba(22, 22, 22, 0.7);
                backdrop-filter: blur(10px);
                border: 1px solid rgba(212, 175, 55, 0.1);
            }
            .sidebar-active {
                background: linear-gradient(90deg, rgba(212, 175, 55, 0.15) 0%, rgba(212, 175, 55, 0) 100%);
                border-left: 3px solid #D4AF37;
            }
        }
        :root {
            --primary: #D4AF37;
            --background-dark: #0D0D0D;
            --card-dark: #161616;
        }
        ::-webkit-scrollbar {
            width: 6px;
        }
        ::-webkit-scrollbar-track {
            background: #0D0D0D;
        }
        ::-webkit-scrollbar-thumb {
            background: #333;
            border-radius: 10px;
        }
        ::-webkit-scrollbar-thumb:hover {
            background: #D4AF37;
        }
        .metric-chart {
            max-width: 100%;
            height: auto;
        }
        .stat-badge {
            display: inline-flex;
            align-items: center;
            gap: 0.5rem;
            padding: 0.5rem 1rem;
            background: rgba(212, 175, 55, 0.1);
            border: 1px solid rgba(212, 175, 55, 0.3);
            border-radius: 0.75rem;
            font-size: 0.875rem;
            color: #D4AF37;
        }
    </style>
    <script>
        tailwind.config = {
            darkMode: "class",
            theme: {
                extend: {
                    colors: {
                        primary: "#D4AF37",
                        "background-light": "#F8F5F0",
                        "background-dark": "#0D0D0D",
                        "card-dark": "#161616",
                        "accent-gold": "#D4AF37",
                        "accent-red": "#FF4D4D",
                    },
                    fontFamily: {
                        display: ["Playfair Display", "serif"],
                        sans: ["Inter", "sans-serif"],
                    },
                    borderRadius: {
                        DEFAULT: "12px",
                    },
                },
            },
        };
    </script>
</head>
<body class="bg-background-light dark:bg-background-dark text-slate-800 dark:text-stone-300 min-h-screen flex">
    <!-- Shared Sidebar -->
    <jsp:include page="../includes/sidebar.jsp" />

    <main class="flex-1 overflow-y-auto bg-stone-50 dark:bg-background-dark p-8">
        <!-- Header -->
        <div class="mb-12">
            <div class="flex justify-between items-start mb-8">
                <div>
                    <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Dự Báo Chi Tiết</h2>
                    <div class="flex items-center gap-2 mt-3 text-stone-500 dark:text-stone-400 text-sm">
                        <span class="w-2 h-2 rounded-full bg-purple-500 shadow-[0_0_8px_rgba(168,85,247,0.6)]"></span>
                        AI Forecasting Analytics
                    </div>
                </div>
                <div class="flex gap-3">
                    <button onclick="switchPeriod(7)" class="toggle-btn active px-6 py-2.5 rounded-lg font-semibold text-sm transition-all" data-period="7">
                        7 Ngày
                    </button>
                    <button onclick="switchPeriod(30)" class="toggle-btn px-6 py-2.5 rounded-lg font-semibold text-sm transition-all border border-stone-300 dark:border-stone-700 text-stone-600 dark:text-stone-400" data-period="30">
                        30 Ngày
                    </button>
                </div>
            </div>
        </div>

        <!-- Summary Cards -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
            <!-- Data Status -->
            <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-4">
                    <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Trạng Thái Dữ Liệu</p>
                    <div class="w-10 h-10 rounded-lg bg-green-500/10 flex items-center justify-center">
                        <span class="material-icons-round text-green-500">data_usage</span>
                    </div>
                </div>
                <p class="text-2xl font-display font-bold text-green-500 mb-2" id="dataPoints">-</p>
                <p class="text-xs text-stone-500" id="dataRange">Đang tải...</p>
            </div>

            <!-- Forecast Accuracy -->
            <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-4">
                    <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Độ Chính Xác</p>
                    <div class="w-10 h-10 rounded-lg bg-blue-500/10 flex items-center justify-center">
                        <span class="material-icons-round text-blue-500">verified_user</span>
                    </div>
                </div>
                <p class="text-2xl font-display font-bold text-blue-400 mb-2" id="accuracy">-</p>
                <p class="text-xs text-stone-500" id="accuracyDesc">Tính toán từ 30 ngày trước</p>
            </div>

            <!-- Next Forecast -->
            <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-4">
                    <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Dự Báo Tiếp Theo</p>
                    <div class="w-10 h-10 rounded-lg bg-primary/10 flex items-center justify-center">
                        <span class="material-icons-round text-primary">schedule</span>
                    </div>
                </div>
                <p class="text-2xl font-display font-bold text-primary mb-2" id="nextForecast">-</p>
                <p class="text-xs text-stone-500">Cập nhật mỗi 30 phút</p>
            </div>
        </div>

        <!-- Charts Section -->
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-8 mb-8">
            <!-- Guest Count Chart -->
            <div class="glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-6">
                    <div>
                        <h3 class="text-xl font-display font-bold text-stone-900 dark:text-stone-100">Dự Báo Số Khách</h3>
                        <p class="text-sm text-stone-500 mt-1">Số lượng khách dự kiến hàng ngày</p>
                    </div>
                    <span class="stat-badge">
                        <span class="material-icons-round text-sm">people</span>
                        <span id="guestUnit">7 ngày</span>
                    </span>
                </div>
                <div class="relative h-80">
                    <canvas id="guestChart" class="metric-chart"></canvas>
                </div>
                <div class="mt-6 pt-6 border-t border-stone-200 dark:border-stone-800">
                    <div class="grid grid-cols-3 gap-4 text-center">
                        <div>
                            <p class="text-xs text-stone-500 mb-1">Tối Thiểu</p>
                            <p class="text-lg font-display font-bold text-stone-900 dark:text-white" id="guestMin">-</p>
                        </div>
                        <div>
                            <p class="text-xs text-stone-500 mb-1">Trung Bình</p>
                            <p class="text-lg font-display font-bold text-primary" id="guestAvg">-</p>
                        </div>
                        <div>
                            <p class="text-xs text-stone-500 mb-1">Tối Đa</p>
                            <p class="text-lg font-display font-bold text-stone-900 dark:text-white" id="guestMax">-</p>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Revenue Chart -->
            <div class="glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-6">
                    <div>
                        <h3 class="text-xl font-display font-bold text-stone-900 dark:text-stone-100">Dự Báo Doanh Thu</h3>
                        <p class="text-sm text-stone-500 mt-1">Tổng doanh thu dự kiến hàng ngày</p>
                    </div>
                    <span class="stat-badge">
                        <span class="material-icons-round text-sm">monetization_on</span>
                        <span id="revenueUnit">7 ngày</span>
                    </span>
                </div>
                <div class="relative h-80">
                    <canvas id="revenueChart" class="metric-chart"></canvas>
                </div>
                <div class="mt-6 pt-6 border-t border-stone-200 dark:border-stone-800">
                    <div class="grid grid-cols-3 gap-4 text-center">
                        <div>
                            <p class="text-xs text-stone-500 mb-1">Tối Thiểu</p>
                            <p class="text-lg font-display font-bold text-stone-900 dark:text-white" id="revenueMin">-</p>
                        </div>
                        <div>
                            <p class="text-xs text-stone-500 mb-1">Trung Bình</p>
                            <p class="text-lg font-display font-bold text-primary" id="revenueAvg">-</p>
                        </div>
                        <div>
                            <p class="text-xs text-stone-500 mb-1">Tối Đa</p>
                            <p class="text-lg font-display font-bold text-stone-900 dark:text-white" id="revenueMax">-</p>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Detailed Forecast Table -->
        <div class="glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
            <div class="flex items-center justify-between mb-6">
                <h3 class="text-xl font-display font-bold text-stone-900 dark:text-stone-100">Chi Tiết Dự Báo</h3>
                <button onclick="exportForecast()" class="flex items-center gap-2 px-4 py-2 rounded-lg bg-primary/10 hover:bg-primary/20 text-primary transition-all text-sm font-semibold">
                    <span class="material-icons-round text-sm">download</span>
                    Xuất Excel
                </button>
            </div>
            <div class="overflow-x-auto">
                <table class="w-full text-sm">
                    <thead>
                        <tr class="border-b border-stone-200 dark:border-stone-800">
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">Ngày</th>
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">Khách Thực Tế</th>
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">Dự Báo Khách</th>
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">Độ Tin Cậy</th>
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">DT Thực Tế</th>
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">DT Dự Báo</th>
                            <th class="px-4 py-3 text-left font-semibold text-stone-600 dark:text-stone-400">Trạng Thái</th>
                        </tr>
                    </thead>
                    <tbody id="forecastTable">
                        <tr class="border-b border-stone-200 dark:border-stone-800">
                            <td colspan="7" class="px-4 py-8 text-center text-stone-500">Đang tải dữ liệu...</td>
                        </tr>
                    </tbody>
                </table>
            </div>
        </div>

        <!-- Confidence Legend -->
        <div class="mt-8 p-6 rounded-xl bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800">
            <div class="grid grid-cols-1 md:grid-cols-4 gap-6">
                <div class="flex items-start gap-3">
                    <div class="w-3 h-3 rounded-full bg-green-500 mt-1.5"></div>
                    <div>
                        <p class="font-semibold text-stone-900 dark:text-white text-sm">Cao (80-92%)</p>
                        <p class="text-xs text-stone-500">≥2 năm dữ liệu</p>
                    </div>
                </div>
                <div class="flex items-start gap-3">
                    <div class="w-3 h-3 rounded-full bg-blue-500 mt-1.5"></div>
                    <div>
                        <p class="font-semibold text-stone-900 dark:text-white text-sm">Trung Bình (65-80%)</p>
                        <p class="text-xs text-stone-500">3-12 tháng dữ liệu</p>
                    </div>
                </div>
                <div class="flex items-start gap-3">
                    <div class="w-3 h-3 rounded-full bg-yellow-500 mt-1.5"></div>
                    <div>
                        <p class="font-semibold text-stone-900 dark:text-white text-sm">Thấp (60-75%)</p>
                        <p class="text-xs text-stone-500">≤1 tháng dữ liệu</p>
                    </div>
                </div>
                <div class="flex items-start gap-3">
                    <div class="w-3 h-3 rounded-full bg-stone-400 mt-1.5"></div>
                    <div>
                        <p class="font-semibold text-stone-900 dark:text-white text-sm">Không Có</p>
                        <p class="text-xs text-stone-500">Dữ liệu không đủ</p>
                    </div>
                </div>
            </div>
        </div>
    </main>

    <script>
        let guestChartInstance = null;
        let revenueChartInstance = null;
        let currentPeriod = 7;

        document.addEventListener('DOMContentLoaded', function() {
            loadForecastData();
            // Auto-refresh every 30 minutes
            setInterval(loadForecastData, 30 * 60 * 1000);
        });

        function switchPeriod(days) {
            currentPeriod = days;
            
            // Update button states
            document.querySelectorAll('.toggle-btn').forEach(btn => {
                if (parseInt(btn.dataset.period) === days) {
                    btn.classList.add('active', 'bg-primary', 'text-black');
                    btn.classList.remove('border', 'border-stone-300', 'dark:border-stone-700', 'text-stone-600', 'dark:text-stone-400');
                } else {
                    btn.classList.remove('active', 'bg-primary', 'text-black');
                    btn.classList.add('border', 'border-stone-300', 'dark:border-stone-700', 'text-stone-600', 'dark:text-stone-400');
                }
            });
            
            // Update unit displays
            const unit = days === 7 ? '7 ngày' : '30 ngày';
            document.getElementById('guestUnit').textContent = unit;
            document.getElementById('revenueUnit').textContent = unit;
            
            loadForecastData();
        }

        async function loadForecastData() {
            try {
                // Load data availability
                const baseUrl = '${pageContext.request.contextPath}/admin/forecasting?action=checkData';
                console.log('[Forecasting] Loading from:', baseUrl);
                const dataCheck = await fetch(baseUrl)
                    .then(r => r.json());
                console.log('[Forecasting] Response:', dataCheck);
                
                if (dataCheck.success) {
                    document.getElementById('dataPoints').textContent = dataCheck.totalDataPoints || '-';
                    const startDate = dataCheck.earliestDate
                        ? new Date(dataCheck.earliestDate).toLocaleDateString('vi-VN')
                        : '-';
                    const effectiveEnd = dataCheck.effectiveLatestDate || dataCheck.latestDate;
                    const endDate = effectiveEnd
                        ? new Date(effectiveEnd).toLocaleDateString('vi-VN')
                        : '-';
                    document.getElementById('dataRange').textContent = startDate + ' → ' + endDate;
                    const cutoffText = dataCheck.dataCutoffTime
                        ? (' | Cập nhật đến: ' + new Date(dataCheck.dataCutoffTime).toLocaleString('vi-VN'))
                        : '';
                    document.getElementById('nextForecast').textContent = 
                        dataCheck.canForecast ? ('Sẵn sàng' + cutoffText) : 'Không đủ dữ liệu';
                } else {
                    document.getElementById('nextForecast').textContent = 'Lỗi tải dữ liệu';
                }

                // Load guest forecast
                const guestUrl = '${pageContext.request.contextPath}/admin/forecasting?action=guestForecast&days=' + currentPeriod;
                const guestForecast = await fetch(guestUrl)
                    .then(r => r.json());
                
                // Load revenue forecast
                const revenueUrl = '${pageContext.request.contextPath}/admin/forecasting?action=revenueForecast&days=' + currentPeriod;
                const revenueForecast = await fetch(revenueUrl)
                    .then(r => r.json());

                // Load actual data (past 7 days for comparison)
                const actualUrl = '${pageContext.request.contextPath}/admin/forecasting?action=actualData&days=7';
                const actualDataResp = await fetch(actualUrl)
                    .then(r => r.json());

                // Load accuracy
                const accuracyUrl = '${pageContext.request.contextPath}/admin/forecasting?action=accuracy&daysBack=30';
                const accuracy = await fetch(accuracyUrl)
                    .then(r => r.json());

                if (accuracy.success) {
                    document.getElementById('accuracy').textContent = Math.round(accuracy.accuracy) + '%';
                    document.getElementById('accuracyDesc').textContent = (accuracy.predictionsCompared || 0) + ' dự báo so sánh';
                }

                // Update charts and tables
                if (guestForecast.success && guestForecast.forecasts) {
                    updateGuestChart(guestForecast.forecasts);
                    updateStats('guest', guestForecast.forecasts);
                }

                if (revenueForecast.success && revenueForecast.forecasts) {
                    updateRevenueChart(revenueForecast.forecasts);
                    updateStats('revenue', revenueForecast.forecasts);
                }

                if (guestForecast.success && revenueForecast.success) {
                    const actualData = actualDataResp.success ? actualDataResp.actualData : [];
                    updateForecastTable(guestForecast.forecasts, revenueForecast.forecasts, actualData);
                }
            } catch (error) {
                console.error('Error loading forecast data:', error);
                document.getElementById('nextForecast').textContent = 'Không thể kết nối';
            }
        }

        function updateGuestChart(forecasts) {
            const ctx = document.getElementById('guestChart').getContext('2d');
            const labels = forecasts.map(f => new Date(f.date).toLocaleDateString('vi-VN'));
            const data = forecasts.map(f => f.predictedGuests || 0);
            const confidences = forecasts.map(f => f.confidence || 0);

            if (guestChartInstance) {
                guestChartInstance.destroy();
            }

            guestChartInstance = new Chart(ctx, {
                type: 'line',
                data: {
                    labels: labels,
                    datasets: [{
                        label: 'Dự Báo Khách',
                        data: data,
                        borderColor: '#60A5FA',
                        backgroundColor: 'rgba(96, 165, 250, 0.1)',
                        borderWidth: 3,
                        tension: 0.4,
                        fill: true,
                        pointBackgroundColor: '#60A5FA',
                        pointBorderColor: '#1F2937',
                        pointRadius: 5,
                        pointHoverRadius: 7
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    plugins: {
                        legend: {
                            display: false
                        }
                    },
                    scales: {
                        y: {
                            beginAtZero: true,
                            grid: {
                                color: '#444'
                            },
                            ticks: {
                                color: '#999'
                            }
                        },
                        x: {
                            grid: {
                                display: false
                            },
                            ticks: {
                                color: '#999'
                            }
                        }
                    }
                }
            });
        }

        function updateRevenueChart(forecasts) {
            const ctx = document.getElementById('revenueChart').getContext('2d');
            const labels = forecasts.map(f => new Date(f.date).toLocaleDateString('vi-VN'));
            const data = forecasts.map(f => (f.predictedRevenue || 0) / 1000000);

            if (revenueChartInstance) {
                revenueChartInstance.destroy();
            }

            revenueChartInstance = new Chart(ctx, {
                type: 'bar',
                data: {
                    labels: labels,
                    datasets: [{
                        label: 'Dự Báo Doanh Thu (Triệu)',
                        data: data,
                        backgroundColor: '#D4AF37',
                        borderColor: '#D4AF37',
                        borderWidth: 0,
                        borderRadius: 8,
                        hoverBackgroundColor: '#E8C547'
                    }]
                },
                options: {
                    responsive: true,
                    maintainAspectRatio: false,
                    indexAxis: undefined,
                    plugins: {
                        legend: {
                            display: false
                        }
                    },
                    scales: {
                        y: {
                            beginAtZero: true,
                            grid: {
                                color: '#444'
                            },
                            ticks: {
                                color: '#999'
                            }
                        },
                        x: {
                            grid: {
                                display: false
                            },
                            ticks: {
                                color: '#999'
                            }
                        }
                    }
                }
            });
        }

        function updateStats(type, forecasts) {
            if (!forecasts || forecasts.length === 0) return;

            const key = type === 'guest' ? 'predictedGuests' : 'predictedRevenue';
            const values = forecasts.map(f => f[key] || 0);
            const min = Math.min(...values);
            const max = Math.max(...values);
            const avg = values.reduce((a, b) => a + b, 0) / values.length;

            const prefix = type === 'revenue' ? '' : '';
            const suffix = type === 'revenue' ? 'M' : '';

            if (type === 'guest') {
                document.getElementById('guestMin').textContent = Math.round(min) + suffix;
                document.getElementById('guestMax').textContent = Math.round(max) + suffix;
                document.getElementById('guestAvg').textContent = Math.round(avg) + suffix;
            } else {
                document.getElementById('revenueMin').textContent = Math.round(min / 1000000) + 'M';
                document.getElementById('revenueMax').textContent = Math.round(max / 1000000) + 'M';
                document.getElementById('revenueAvg').textContent = Math.round(avg / 1000000) + 'M';
            }
        }

        function updateForecastTable(guestForecasts, revenueForecasts, actualData) {
            const tbody = document.getElementById('forecastTable');
            tbody.innerHTML = '';

            // Create a map of actual data by date for quick lookup
            const actualMap = {};
            if (actualData && actualData.length > 0) {
                actualData.forEach(item => {
                    const dateKey = new Date(item.date).toISOString().split('T')[0];
                    actualMap[dateKey] = item;
                });
            }

            for (let i = 0; i < Math.max(guestForecasts.length, revenueForecasts.length); i++) {
                const guest = guestForecasts[i] || {};
                const revenue = revenueForecasts[i] || {};
                
                const forecastDate = new Date(guest.date || revenue.date);
                const date = forecastDate.toLocaleDateString('vi-VN');
                const dayName = forecastDate.toLocaleDateString('vi-VN', { weekday: 'short' });
                const dateKey = forecastDate.toISOString().split('T')[0];
                
                // Get actual data if exists
                const actual = actualMap[dateKey];
                const actualGuests = actual ? actual.guestCount : null;
                const actualRevenue = actual ? actual.revenue : null;
                
                const confGuest = guest.confidence || 0;
                
                let statusGuest = '';
                if (confGuest >= 80) statusGuest = '<span class="text-xs px-2 py-1 rounded bg-green-500/20 text-green-500 font-semibold">Cao</span>';
                else if (confGuest >= 65) statusGuest = '<span class="text-xs px-2 py-1 rounded bg-blue-500/20 text-blue-500 font-semibold">TB</span>';
                else statusGuest = '<span class="text-xs px-2 py-1 rounded bg-yellow-500/20 text-yellow-500 font-semibold">Thấp</span>';

                const row =
                    '<tr class="border-b border-stone-200 dark:border-stone-800 hover:bg-stone-50 dark:hover:bg-stone-900 transition-colors">' +
                        '<td class="px-4 py-4">' +
                            '<div class="font-semibold text-stone-900 dark:text-white">' + date + '</div>' +
                            '<div class="text-xs text-stone-500">' + dayName + '</div>' +
                        '</td>' +
                        '<td class="px-4 py-4">' +
                            (actualGuests !== null 
                                ? '<span class="font-semibold text-green-400">' + actualGuests + ' khách</span>'
                                : '<span class="text-xs text-stone-500">-</span>') +
                        '</td>' +
                        '<td class="px-4 py-4 font-semibold text-blue-400">' + Math.round(guest.predictedGuests || 0) + ' khách</td>' +
                        '<td class="px-4 py-4">' +
                            '<div class="flex items-center gap-2">' +
                                '<div class="w-24 h-2 bg-stone-300 dark:bg-stone-700 rounded-full overflow-hidden">' +
                                    '<div class="h-full bg-green-500" style="width: ' + confGuest + '%"></div>' +
                                '</div>' +
                                '<span class="text-xs font-bold text-stone-500">' + Math.round(confGuest) + '%</span>' +
                            '</div>' +
                        '</td>' +
                        '<td class="px-4 py-4">' +
                            (actualRevenue !== null 
                                ? '<span class="font-semibold text-green-400">' + Math.round(actualRevenue / 1000000) + 'M</span>'
                                : '<span class="text-xs text-stone-500">-</span>') +
                        '</td>' +
                        '<td class="px-4 py-4 font-semibold text-primary">' + Math.round((revenue.predictedRevenue || 0) / 1000000) + 'M</td>' +
                        '<td class="px-4 py-4">' + statusGuest + '</td>' +
                    '</tr>';
                tbody.innerHTML += row;
            }
        }

        function exportForecast() {
            alert('Chức năng xuất Excel sẽ được cung cấp trong phiên bản tiếp theo');
        }
    </script>
</body>
</html>
