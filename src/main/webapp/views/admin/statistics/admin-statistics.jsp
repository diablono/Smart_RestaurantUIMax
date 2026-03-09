<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi">
<head>
    <meta charset="utf-8"/>
    <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
    <title>Thống Kê Dữ Liệu - Vesper</title>
    <script src="https://cdn.tailwindcss.com?plugins=forms,typography"></script>
    <script src="https://cdn.jsdelivr.net/npm/chart.js"></script>
    <link href="https://fonts.googleapis.com" rel="preconnect"/>
    <link crossorigin="" href="https://fonts.gstatic.com" rel="preconnect"/>
    <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,700;1,400&amp;family=Inter:wght@300;400;500;600&amp;family=Material+Icons+Round&amp;display=swap" rel="stylesheet"/>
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
                    },
                    fontFamily: {
                        display: ["Playfair Display", "serif"],
                        sans: ["Inter", "sans-serif"],
                    },
                },
            },
        };
    </script>
</head>
<body class="bg-background-light dark:bg-background-dark text-slate-800 dark:text-stone-300 min-h-screen flex">
    <jsp:include page="../includes/sidebar.jsp" />

    <main class="flex-1 overflow-y-auto bg-stone-50 dark:bg-background-dark p-8">
        <div class="mb-8 flex items-center justify-between">
            <div>
                <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Thống Kê Dữ Liệu</h2>
                <p class="mt-2 text-stone-500 text-sm">Doanh thu, số khách, khách hàng mới và đơn hàng theo ngày</p>
            </div>
            <div class="flex items-center gap-2 flex-wrap justify-end">
                <label for="monthPicker" class="text-sm text-stone-500">Tháng</label>
                <input id="monthPicker" type="month" class="px-3 py-2 rounded-lg border border-stone-300 dark:border-stone-700 bg-white dark:bg-card-dark text-sm">
                <button id="previousMonthBtn" class="px-3 py-2 rounded-lg border border-stone-300 dark:border-stone-700 text-sm">Tháng trước</button>
                <button id="nextMonthBtn" class="px-3 py-2 rounded-lg border border-stone-300 dark:border-stone-700 text-sm">Tháng sau</button>
                <button id="currentMonthBtn" class="px-3 py-2 rounded-lg border border-stone-300 dark:border-stone-700 text-sm">Tháng này</button>
                <button id="previousYearBtn" class="px-3 py-2 rounded-lg border border-stone-300 dark:border-stone-700 text-sm">Cùng kỳ năm trước</button>
                <button id="reloadBtn" class="px-4 py-2 rounded-lg bg-primary text-black font-semibold text-sm">Tải dữ liệu</button>
            </div>
        </div>

        <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-8">
            <div class="glass-card rounded-2xl p-5 border border-stone-200 dark:border-stone-800">
                <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Tổng Doanh Thu</p>
                <p id="totalRevenue" class="text-2xl font-display font-bold text-primary">-</p>
            </div>
            <div class="glass-card rounded-2xl p-5 border border-stone-200 dark:border-stone-800">
                <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Tổng Khách</p>
                <p id="totalGuests" class="text-2xl font-display font-bold text-blue-400">-</p>
            </div>
            <div class="glass-card rounded-2xl p-5 border border-stone-200 dark:border-stone-800">
                <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Tổng Đơn</p>
                <p id="totalOrders" class="text-2xl font-display font-bold text-green-500">-</p>
            </div>
            <div class="glass-card rounded-2xl p-5 border border-stone-200 dark:border-stone-800">
                <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Khách Hàng Mới</p>
                <p id="totalNewCustomers" class="text-2xl font-display font-bold text-purple-400">-</p>
            </div>
        </div>

        <div class="grid grid-cols-1 lg:grid-cols-2 gap-6 mb-8">
            <div class="glass-card rounded-3xl p-6 border border-stone-200 dark:border-stone-800">
                <h3 class="text-lg font-display font-bold mb-4 text-stone-900 dark:text-stone-100">Doanh Thu Theo Ngày</h3>
                <div class="h-72"><canvas id="revenueChart"></canvas></div>
            </div>
            <div class="glass-card rounded-3xl p-6 border border-stone-200 dark:border-stone-800">
                <h3 class="text-lg font-display font-bold mb-4 text-stone-900 dark:text-stone-100">Khách - Đơn - Khách Mới</h3>
                <div class="h-72"><canvas id="volumeChart"></canvas></div>
            </div>
        </div>

        <div class="glass-card rounded-3xl p-6 border border-stone-200 dark:border-stone-800">
            <h3 class="text-lg font-display font-bold mb-4 text-stone-900 dark:text-stone-100">Chi Tiết Mỗi Ngày</h3>
            <div class="overflow-x-auto">
                <table class="w-full text-sm">
                    <thead>
                        <tr class="border-b border-stone-200 dark:border-stone-800">
                            <th class="text-left py-3 px-2 text-stone-500">Ngày</th>
                            <th class="text-left py-3 px-2 text-stone-500">Doanh thu</th>
                            <th class="text-left py-3 px-2 text-stone-500">Số khách</th>
                            <th class="text-left py-3 px-2 text-stone-500">Số đơn</th>
                            <th class="text-left py-3 px-2 text-stone-500">Khách hàng mới</th>
                        </tr>
                    </thead>
                    <tbody id="dailyTableBody">
                        <tr><td colspan="5" class="py-8 text-center text-stone-500">Đang tải dữ liệu...</td></tr>
                    </tbody>
                </table>
            </div>
        </div>
    </main>

    <script>
        const contextPath = '${pageContext.request.contextPath}';
        let revenueChart;
        let volumeChart;

        function formatCurrency(value) {
            return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', maximumFractionDigits: 0 }).format(value || 0);
        }

        function monthParts() {
            const input = document.getElementById('monthPicker').value;
            if (!input) {
                const now = new Date();
                return { year: now.getFullYear(), month: now.getMonth() + 1 };
            }
            const [year, month] = input.split('-').map(Number);
            return { year, month };
        }

        function setMonthPicker(year, month) {
            const mm = String(month).padStart(2, '0');
            document.getElementById('monthPicker').value = year + '-' + mm;
        }

        function setToCurrentMonth() {
            const now = new Date();
            setMonthPicker(now.getFullYear(), now.getMonth() + 1);
            loadMonthlyData();
        }

        function setToPreviousYearSameMonth() {
            const now = new Date();
            const currentPicker = document.getElementById('monthPicker').value;

            if (!currentPicker) {
                setMonthPicker(now.getFullYear() - 1, now.getMonth() + 1);
                loadMonthlyData();
                return;
            }

            const parts = currentPicker.split('-').map(Number);
            const year = parts[0] - 1;
            const month = parts[1];
            setMonthPicker(year, month);
            loadMonthlyData();
        }

        function shiftMonth(step) {
            const currentPicker = document.getElementById('monthPicker').value;
            let baseDate;

            if (currentPicker) {
                const parts = currentPicker.split('-').map(Number);
                baseDate = new Date(parts[0], parts[1] - 1, 1);
            } else {
                const now = new Date();
                baseDate = new Date(now.getFullYear(), now.getMonth(), 1);
            }

            baseDate.setMonth(baseDate.getMonth() + step);
            setMonthPicker(baseDate.getFullYear(), baseDate.getMonth() + 1);
            loadMonthlyData();
        }

        function setToPreviousMonth() {
            shiftMonth(-1);
        }

        function setToNextMonth() {
            shiftMonth(1);
        }

        async function loadMonthlyData() {
            const { year, month } = monthParts();
            const url = contextPath + '/admin/statistics?action=monthlyData&year=' + year + '&month=' + month;

            const response = await fetch(url);
            const data = await response.json();

            if (!data.success) {
                document.getElementById('dailyTableBody').innerHTML = '<tr><td colspan="5" class="py-8 text-center text-red-400">Không tải được dữ liệu thống kê</td></tr>';
                return;
            }

            renderSummary(data.summary || {});
            renderCharts(data);
            renderTable(data.dailyRows || []);
        }

        function renderSummary(summary) {
            document.getElementById('totalRevenue').textContent = formatCurrency(summary.totalRevenue || 0);
            document.getElementById('totalGuests').textContent = summary.totalGuests || 0;
            document.getElementById('totalOrders').textContent = summary.totalOrders || 0;
            document.getElementById('totalNewCustomers').textContent = summary.totalNewCustomers || 0;
        }

        function renderCharts(data) {
            const labels = data.labels || [];
            const revenueSeries = data.revenueSeries || [];
            const guestSeries = data.guestSeries || [];
            const orderSeries = data.orderSeries || [];
            const newCustomerSeries = data.newCustomerSeries || [];

            if (revenueChart) {
                revenueChart.destroy();
            }
            if (volumeChart) {
                volumeChart.destroy();
            }

            revenueChart = new Chart(document.getElementById('revenueChart').getContext('2d'), {
                type: 'bar',
                data: {
                    labels,
                    datasets: [{
                        label: 'Doanh thu',
                        data: revenueSeries,
                        backgroundColor: '#D4AF37',
                        borderRadius: 6,
                    }]
                },
                options: { responsive: true, maintainAspectRatio: false }
            });

            volumeChart = new Chart(document.getElementById('volumeChart').getContext('2d'), {
                type: 'line',
                data: {
                    labels,
                    datasets: [
                        { label: 'Số khách', data: guestSeries, borderColor: '#60A5FA', tension: 0.35 },
                        { label: 'Số đơn', data: orderSeries, borderColor: '#22C55E', tension: 0.35 },
                        { label: 'Khách mới', data: newCustomerSeries, borderColor: '#C084FC', tension: 0.35 }
                    ]
                },
                options: { responsive: true, maintainAspectRatio: false }
            });
        }

        function renderTable(rows) {
            const body = document.getElementById('dailyTableBody');
            if (!rows.length) {
                body.innerHTML = '<tr><td colspan="5" class="py-8 text-center text-stone-500">Không có dữ liệu trong tháng này</td></tr>';
                return;
            }

            body.innerHTML = rows.map(function (row) {
                return '<tr class="border-b border-stone-200 dark:border-stone-800">'
                    + '<td class="py-3 px-2">' + (row.date || '') + '</td>'
                    + '<td class="py-3 px-2">' + formatCurrency(row.revenue || 0) + '</td>'
                    + '<td class="py-3 px-2">' + (row.guests || 0) + '</td>'
                    + '<td class="py-3 px-2">' + (row.orders || 0) + '</td>'
                    + '<td class="py-3 px-2">' + (row.newCustomers || 0) + '</td>'
                    + '</tr>';
            }).join('');
        }

        document.getElementById('reloadBtn').addEventListener('click', loadMonthlyData);
        document.getElementById('previousMonthBtn').addEventListener('click', setToPreviousMonth);
        document.getElementById('nextMonthBtn').addEventListener('click', setToNextMonth);
        document.getElementById('currentMonthBtn').addEventListener('click', setToCurrentMonth);
        document.getElementById('previousYearBtn').addEventListener('click', setToPreviousYearSameMonth);

        document.addEventListener('DOMContentLoaded', () => {
            const now = new Date();
            const mm = String(now.getMonth() + 1).padStart(2, '0');
            document.getElementById('monthPicker').value = now.getFullYear() + '-' + mm;
            loadMonthlyData();
        });
    </script>
</body>
</html>
