<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi"><head>
        <meta charset="utf-8"/>
        <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
        <title>Dashboard - Vesper</title>
        <script src="https://cdn.tailwindcss.com?plugins=forms,typography"></script>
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
            <!-- Header Section -->
            <div class="mb-12">
                <div class="flex justify-between items-start mb-8">
                    <div>
                        <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Tổng Quan Quản Lý</h2>
                        <div class="flex items-center gap-2 mt-3 text-stone-500 dark:text-stone-400 text-sm">
                            <span class="w-2 h-2 rounded-full bg-green-500 shadow-[0_0_8px_rgba(34,197,94,0.6)]"></span>
                            Vesper Executive Suite
                        </div>
                    </div>
                </div>

                <!-- Key Stats Cards -->
                <div class="grid grid-cols-1 md:grid-cols-4 gap-6">
                    <!-- Doanh Thu -->
                    <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                        <div class="flex items-center justify-between mb-4">
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Doanh Thu (24H)</p>
                            <div class="w-10 h-10 rounded-lg bg-green-500/10 flex items-center justify-center">
                                <span class="material-icons-round text-green-500">trending_up</span>
                            </div>
                        </div>
                        <p class="text-3xl font-display font-bold text-primary mb-2">
                            <c:choose>
                                <c:when test="${not empty todayRevenue}">
                                    ${String.format('%,.0f', todayRevenue / 1000000)}M
                                </c:when>
                                <c:otherwise>
                                    125.4M
                                </c:otherwise>
                            </c:choose>
                        </p>
                        <p class="text-xs text-green-500">+18% vs hôm qua</p>
                    </div>

                    <!-- Dự Báo Khách -->
                    <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                        <div class="flex items-center justify-between mb-4">
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Dự Báo Khách</p>
                            <div class="w-10 h-10 rounded-lg bg-purple-500/10 flex items-center justify-center">
                                <span class="material-icons-round text-purple-500">auto_awesome</span>
                            </div>
                        </div>
                        <p class="text-3xl font-display font-bold text-white mb-2">128</p>
                        <p class="text-xs text-stone-500">Dự kiến 19h-21h</p>
                    </div>

                    <!-- Bàn Trống -->
                    <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                        <div class="flex items-center justify-between mb-4">
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Bàn Trống</p>
                            <div class="w-10 h-10 rounded-lg bg-blue-500/10 flex items-center justify-center">
                                <span class="material-icons-round text-blue-500">event_seat</span>
                            </div>
                        </div>
                        <p class="text-3xl font-display font-bold text-blue-400 mb-2">15/28</p>
                        <p class="text-xs text-stone-500">+2 bàn vừa trống</p>
                    </div>

                    <!-- Cảnh Báo Kho -->
                    <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                        <div class="flex items-center justify-between mb-4">
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Cảnh Báo Kho</p>
                            <div class="w-10 h-10 rounded-lg bg-red-500/10 flex items-center justify-center">
                                <span class="material-icons-round text-red-500">priority_high</span>
                            </div>
                        </div>
                        <p class="text-3xl font-display font-bold text-red-500 mb-2">3</p>
                        <p class="text-xs text-stone-500">items cần restock</p>
                    </div>
                </div>
            </div>

            <!-- AI Forecast Section -->
            <div class="mb-12 grid grid-cols-1 lg:grid-cols-3 gap-6">
                <!-- Guest Count Forecast -->
                <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                    <div class="flex items-center justify-between mb-4">
                        <div>
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Dự Báo Khách</p>
                            <p class="text-sm text-stone-400 mt-1">7 ngày tới</p>
                        </div>
                        <div class="w-10 h-10 rounded-lg bg-blue-500/10 flex items-center justify-center">
                            <span class="material-icons-round text-blue-500">trending_up</span>
                        </div>
                    </div>
                    <p class="text-3xl font-display font-bold text-blue-400 mb-2" id="forecastGuests">-</p>
                    <div class="text-xs text-stone-400 mb-4">
                        <div id="guestForecastDetail">Đang tải dữ liệu...</div>
                    </div>
                    <div class="h-12 bg-stone-100 dark:bg-stone-900 rounded-lg flex items-center justify-center text-xs text-stone-500">
                        <div id="guestChart" class="w-full h-full flex items-end gap-1 px-2">
                            <div class="flex-1 h-1/3 bg-blue-400/30 rounded"></div>
                            <div class="flex-1 h-1/2 bg-blue-400/50 rounded"></div>
                            <div class="flex-1 h-2/3 bg-blue-400/70 rounded"></div>
                            <div class="flex-1 h-1/2 bg-blue-400/50 rounded"></div>
                            <div class="flex-1 h-4/5 bg-blue-400 rounded"></div>
                        </div>
                    </div>
                </div>

                <!-- Revenue Forecast -->
                <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                    <div class="flex items-center justify-between mb-4">
                        <div>
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Dự Báo Doanh Thu</p>
                            <p class="text-sm text-stone-400 mt-1">7 ngày tới</p>
                        </div>
                        <div class="w-10 h-10 rounded-lg bg-primary/10 flex items-center justify-center">
                            <span class="material-icons-round text-primary">monetization_on</span>
                        </div>
                    </div>
                    <p class="text-3xl font-display font-bold text-primary mb-2" id="forecastRevenue">-</p>
                    <div class="text-xs text-stone-400 mb-4">
                        <div id="revenueForecastDetail">Đang tải dữ liệu...</div>
                    </div>
                    <div class="h-12 bg-stone-100 dark:bg-stone-900 rounded-lg flex items-center justify-center text-xs text-stone-500">
                        <div id="revenueChart" class="w-full h-full flex items-end gap-1 px-2">
                            <div class="flex-1 h-2/5 bg-primary/30 rounded"></div>
                            <div class="flex-1 h-3/5 bg-primary/50 rounded"></div>
                            <div class="flex-1 h-4/5 bg-primary/70 rounded"></div>
                            <div class="flex-1 h-1/2 bg-primary/50 rounded"></div>
                            <div class="flex-1 h-3/4 bg-primary rounded"></div>
                        </div>
                    </div>
                </div>

                <!-- Forecast Confidence -->
                <div class="glass-card bg-white dark:bg-card-dark rounded-2xl p-6 border border-stone-200 dark:border-stone-800">
                    <div class="flex items-center justify-between mb-4">
                        <div>
                            <p class="text-xs font-bold uppercase tracking-wider text-stone-500">Độ Chính Xác</p>
                            <p class="text-sm text-stone-400 mt-1">AI Forecasting</p>
                        </div>
                        <div class="w-10 h-10 rounded-lg bg-green-500/10 flex items-center justify-center">
                            <span class="material-icons-round text-green-500">psychology</span>
                        </div>
                    </div>
                    <div class="space-y-4">
                        <div>
                            <div class="flex justify-between items-center mb-1">
                                <p class="text-xs text-stone-400">Khách hàng</p>
                                <p class="text-sm font-bold text-green-500" id="guestConfidence">72%</p>
                            </div>
                            <div class="h-1.5 bg-stone-200 dark:bg-stone-800 rounded-full overflow-hidden">
                                <div class="h-full bg-green-500 rounded-full w-[72%]"></div>
                            </div>
                        </div>
                        <div>
                            <div class="flex justify-between items-center mb-1">
                                <p class="text-xs text-stone-400">Doanh thu</p>
                                <p class="text-sm font-bold text-green-500" id="revenueConfidence">68%</p>
                            </div>
                            <div class="h-1.5 bg-stone-200 dark:bg-stone-800 rounded-full overflow-hidden">
                                <div class="h-full bg-green-500 rounded-full w-[68%]"></div>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Floor Plan Section -->
            <div class="mb-12 glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-6">
                    <div>
                        <h3 class="text-2xl font-display font-bold text-stone-900 dark:text-stone-100">Sơ Đồ Tầng & Quản Lý Bàn</h3>
                        <p class="text-sm text-stone-500 mt-1">Theo dõi trạng thái bàn real-time</p>
                    </div>
                    <div class="flex items-center gap-2 px-4 py-2 bg-stone-100 dark:bg-stone-900 rounded-lg">
                        <span class="w-2 h-2 rounded-full bg-green-500 animate-pulse"></span>
                        <span class="text-xs font-semibold text-stone-600 dark:text-stone-300">Live</span>
                    </div>
                </div>

                <!-- Table Stats -->
                <div class="grid grid-cols-3 gap-4 mb-8">
                    <div class="p-4 bg-stone-50 dark:bg-stone-900 rounded-xl border border-stone-200 dark:border-stone-800">
                        <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Đã Đặt</p>
                        <p class="text-2xl font-display font-bold text-primary">04</p>
                    </div>
                    <div class="p-4 bg-stone-50 dark:bg-stone-900 rounded-xl border border-stone-200 dark:border-stone-800">
                        <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Đang Dùng</p>
                        <p class="text-2xl font-display font-bold text-blue-400">08</p>
                    </div>
                    <div class="p-4 bg-stone-50 dark:bg-stone-900 rounded-xl border border-stone-200 dark:border-stone-800">
                        <p class="text-xs uppercase tracking-wider text-stone-500 mb-2">Trống</p>
                        <p class="text-2xl font-display font-bold text-green-400">15</p>
                    </div>
                </div>

                <!-- Zone Tabs -->
                <div class="mb-6 flex gap-2 border-b border-stone-200 dark:border-stone-800">
                    <button onclick="filterZone('all')" class="zone-tab active px-6 py-3 font-medium text-sm border-b-2 border-primary text-primary">Tất Cả Khu Vực</button>
                    <button onclick="filterZone('window')" class="zone-tab px-6 py-3 font-medium text-sm border-b-2 border-transparent text-stone-500 hover:text-primary">Khu Vực Cửa Sổ</button>
                    <button onclick="filterZone('garden')" class="zone-tab px-6 py-3 font-medium text-sm border-b-2 border-transparent text-stone-500 hover:text-primary">Khu Vườn Nhiệt Đới</button>
                    <button onclick="filterZone('vip')" class="zone-tab px-6 py-3 font-medium text-sm border-b-2 border-transparent text-stone-500 hover:text-primary">Khu VIP</button>
                </div>

                <!-- Tables Grid -->
                <div class="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 xl:grid-cols-5 gap-4">
                    <!-- Available Table -->
                    <div class="p-4 rounded-xl border-2 border-green-400/30 bg-green-500/5 cursor-pointer hover:border-green-400/60 transition-all">
                        <div class="flex justify-between items-start mb-3">
                            <div>
                                <p class="text-2xl font-display font-bold text-stone-900 dark:text-white">Bàn 01</p>
                                <p class="text-xs text-stone-500">4 người</p>
                            </div>
                            <span class="px-2 py-1 text-xs font-bold bg-green-400/20 text-green-500 rounded">Trống</span>
                        </div>
                        <p class="text-xs text-stone-500 mb-3">Cửa Sổ</p>
                        <button class="w-full py-2 text-xs font-semibold text-green-500 border border-green-400/50 rounded-lg hover:bg-green-400/10 transition-all">Chọn</button>
                    </div>

                    <!-- Reserved Table -->
                    <div class="p-4 rounded-xl border-2 border-orange-400/30 bg-orange-500/5 cursor-pointer hover:border-orange-400/60 transition-all">
                        <div class="flex justify-between items-start mb-3">
                            <div>
                                <p class="text-2xl font-display font-bold text-stone-900 dark:text-white">Bàn 02</p>
                                <p class="text-xs text-stone-500">2 người</p>
                            </div>
                            <span class="px-2 py-1 text-xs font-bold bg-orange-400/20 text-orange-500 rounded">Đã Đặt</span>
                        </div>
                        <p class="text-xs text-stone-500 mb-3">Cửa Sổ</p>
                        <button class="w-full py-2 text-xs font-semibold text-orange-500 border border-orange-400/50 rounded-lg hover:bg-orange-400/10 transition-all">Chi Tiết</button>
                    </div>

                    <!-- Occupied Table -->
                    <div class="p-4 rounded-xl border-2 border-red-400/30 bg-red-500/5 cursor-pointer hover:border-red-400/60 transition-all">
                        <div class="flex justify-between items-start mb-3">
                            <div>
                                <p class="text-2xl font-display font-bold text-stone-900 dark:text-white">Bàn 03</p>
                                <p class="text-xs text-stone-500">6 người</p>
                            </div>
                            <span class="px-2 py-1 text-xs font-bold bg-red-400/20 text-red-500 rounded">Đang Dùng</span>
                        </div>
                        <p class="text-xs text-stone-500 mb-3">Vườn Nhiệt Đới</p>
                        <button class="w-full py-2 text-xs font-semibold text-red-500 border border-red-400/50 rounded-lg hover:bg-red-400/10 transition-all">Thanh Toán</button>
                    </div>

                    <!-- Available Table -->
                    <div class="p-4 rounded-xl border-2 border-green-400/30 bg-green-500/5 cursor-pointer hover:border-green-400/60 transition-all">
                        <div class="flex justify-between items-start mb-3">
                            <div>
                                <p class="text-2xl font-display font-bold text-stone-900 dark:text-white">Bàn 04</p>
                                <p class="text-xs text-stone-500">4 người</p>
                            </div>
                            <span class="px-2 py-1 text-xs font-bold bg-green-400/20 text-green-500 rounded">Trống</span>
                        </div>
                        <p class="text-xs text-stone-500 mb-3">VIP</p>
                        <button class="w-full py-2 text-xs font-semibold text-green-500 border border-green-400/50 rounded-lg hover:bg-green-400/10 transition-all">Chọn</button>
                    </div>

                    <!-- Available Table -->
                    <div class="p-4 rounded-xl border-2 border-green-400/30 bg-green-500/5 cursor-pointer hover:border-green-400/60 transition-all">
                        <div class="flex justify-between items-start mb-3">
                            <div>
                                <p class="text-2xl font-display font-bold text-stone-900 dark:text-white">Bàn 05</p>
                                <p class="text-xs text-stone-500">8 người</p>
                            </div>
                            <span class="px-2 py-1 text-xs font-bold bg-green-400/20 text-green-500 rounded">Trống</span>
                        </div>
                        <p class="text-xs text-stone-500 mb-3">VIP</p>
                        <button class="w-full py-2 text-xs font-semibold text-green-500 border border-green-400/50 rounded-lg hover:bg-green-400/10 transition-all">Chọn</button>
                    </div>
                </div>
            </div>

            <!-- Management Metrics Section -->
            <div class="grid grid-cols-1 lg:grid-cols-2 gap-8">
                <!-- Top Selling Items -->
                <div class="glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
                    <div class="flex items-center justify-between mb-6">
                        <h3 class="text-xl font-display font-bold text-stone-900 dark:text-stone-100">Món Bán Chạy</h3>
                        <span class="text-xs text-stone-500 font-medium">Top 3</span>
                    </div>
                    <div class="space-y-4">
                        <!-- Item 1 -->
                        <div class="pb-4 border-b border-stone-200 dark:border-stone-800">
                            <div class="flex justify-between items-center mb-2">
                                <h4 class="font-bold text-stone-900 dark:text-white">Wagyu A5 Striploin</h4>
                                <span class="text-primary font-display font-bold">42</span>
                            </div>
                            <div class="w-full h-1.5 bg-stone-200 dark:bg-stone-800 rounded-full overflow-hidden">
                                <div class="h-full bg-primary rounded-full w-[85%]"></div>
                            </div>
                        </div>
                        <!-- Item 2 -->
                        <div class="pb-4 border-b border-stone-200 dark:border-stone-800">
                            <div class="flex justify-between items-center mb-2">
                                <h4 class="font-bold text-stone-900 dark:text-white">Thăn Nội Bò Angus</h4>
                                <span class="text-primary font-display font-bold">35</span>
                            </div>
                            <div class="w-full h-1.5 bg-stone-200 dark:bg-stone-800 rounded-full overflow-hidden">
                                <div class="h-full bg-primary rounded-full w-[70%]"></div>
                            </div>
                        </div>
                        <!-- Item 3 -->
                        <div>
                            <div class="flex justify-between items-center mb-2">
                                <h4 class="font-bold text-stone-900 dark:text-white">Sườn Cừu New Zealand</h4>
                                <span class="text-primary font-display font-bold">28</span>
                            </div>
                            <div class="w-full h-1.5 bg-stone-200 dark:bg-stone-800 rounded-full overflow-hidden">
                                <div class="h-full bg-primary rounded-full w-[55%]"></div>
                            </div>
                        </div>
                    </div>
                </div>

                <!-- Supplier Overview -->
                <div class="glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
                    <div class="flex items-center justify-between mb-6">
                        <h3 class="text-xl font-display font-bold text-stone-900 dark:text-stone-100">Nhà Cung Cấp</h3>
                        <a href="${pageContext.request.contextPath}/admin/supplier" class="text-xs text-primary hover:text-primary/80 font-semibold flex items-center gap-1">
                            Xem Tất Cả
                            <span class="material-icons-round text-sm">arrow_forward</span>
                        </a>
                    </div>
                    <div class="space-y-4">
                        <!-- Stats Row -->
                        <div class="grid grid-cols-3 gap-3 mb-6">
                            <div class="p-3 rounded-xl bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800">
                                <p class="text-xs text-stone-500 mb-1">Tổng NCC</p>
                                <p class="text-xl font-display font-bold text-primary">12</p>
                            </div>
                            <div class="p-3 rounded-xl bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800">
                                <p class="text-xs text-stone-500 mb-1">Chứng Nhận</p>
                                <p class="text-xl font-display font-bold text-green-500">9</p>
                            </div>
                            <div class="p-3 rounded-xl bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800">
                                <p class="text-xs text-stone-500 mb-1">Cần Liên Hệ</p>
                                <p class="text-xl font-display font-bold text-red-500">2</p>
                            </div>
                        </div>
                        <!-- Quick Actions -->
                        <div class="space-y-3">
                            <a href="${pageContext.request.contextPath}/admin/supplier" class="flex items-center justify-between p-3 rounded-xl bg-primary/5 border border-primary/20 hover:bg-primary/10 transition-all cursor-pointer">
                                <div class="flex items-center gap-3">
                                    <div class="w-8 h-8 rounded-lg bg-primary/20 flex items-center justify-center">
                                        <span class="material-icons-round text-primary text-sm">local_shipping</span>
                                    </div>
                                    <div>
                                        <p class="text-sm font-bold text-stone-900 dark:text-white">Quản Lý NCC</p>
                                        <p class="text-xs text-stone-500">CRUD nhà cung cấp</p>
                                    </div>
                                </div>
                                <span class="material-icons-round text-stone-400">chevron_right</span>
                            </a>
                            <div class="flex items-center justify-between p-3 rounded-xl bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800">
                                <div class="flex items-center gap-3">
                                    <div class="w-8 h-8 rounded-lg bg-green-500/20 flex items-center justify-center">
                                        <span class="material-icons-round text-green-500 text-sm">verified</span>
                                    </div>
                                    <div>
                                        <p class="text-sm font-bold text-stone-900 dark:text-white">NCC Uy Tín</p>
                                        <p class="text-xs text-stone-500">ISO 9001, HACCP</p>
                                    </div>
                                </div>
                                <span class="text-xs font-bold text-green-500">75%</span>
                            </div>
                        </div>
                    </div>
                </div>
            </div>

            <!-- Low Stock Alerts Section -->
            <div class="mt-8 glass-card bg-white dark:bg-card-dark rounded-3xl p-8 border border-stone-200 dark:border-stone-800">
                <div class="flex items-center justify-between mb-6">
                    <div>
                        <h3 class="text-xl font-display font-bold text-stone-900 dark:text-stone-100">Cảnh Báo Kho</h3>
                        <p class="text-sm text-stone-500 mt-1">Hàng cần restock ngay</p>
                    </div>
                    <div class="w-8 h-8 rounded-full bg-red-500/10 flex items-center justify-center border border-red-500/20">
                        <span class="material-icons-round text-red-500 text-sm">priority_high</span>
                    </div>
                </div>
                <div class="grid grid-cols-1 md:grid-cols-3 gap-4">
                    <!-- Alert 1 -->
                    <div class="p-4 rounded-xl border-l-4 border-l-red-500 bg-red-500/5">
                        <div class="flex justify-between items-start mb-2">
                            <h4 class="font-bold text-stone-900 dark:text-white">Bò Wagyu</h4>
                            <p class="text-lg font-display font-bold text-red-500">3K</p>
                        </div>
                        <p class="text-xs text-red-500 font-bold uppercase">RESTOCK NOW</p>
                    </div>
                    <!-- Alert 2 -->
                    <div class="p-4 rounded-xl border-l-4 border-l-orange-400 bg-orange-500/5">
                        <div class="flex justify-between items-start mb-2">
                            <h4 class="font-bold text-stone-900 dark:text-white">Truffle Đen</h4>
                            <p class="text-lg font-display font-bold text-orange-400">250g</p>
                        </div>
                        <p class="text-xs text-orange-500 font-bold uppercase">LOW STOCK</p>
                    </div>
                    <!-- Alert 3 -->
                    <div class="p-4 rounded-xl border-l-4 border-l-primary bg-primary/5">
                        <div class="flex justify-between items-start mb-2">
                            <h4 class="font-bold text-stone-900 dark:text-white">Gold Leaf Edible</h4>
                            <p class="text-lg font-display font-bold text-primary">10</p>
                        </div>
                        <p class="text-xs text-primary font-bold uppercase">MONITOR</p>
                    </div>
                </div>
            </div>

            <script>
                // Initialize forecasting on page load
                document.addEventListener('DOMContentLoaded', function() {
                    loadForecasts();
                    // Refresh forecasts every 30 minutes
                    setInterval(loadForecasts, 30 * 60 * 1000);
                });

                async function loadForecasts() {
                    try {
                        // Check data availability
                        const contextPath = '${pageContext.request.contextPath}' || '';
                        const baseUrl = contextPath + '/admin/forecasting';
                        
                        // Check data availability
                        const dataCheckUrl = baseUrl + '?action=checkData';
                        console.log('[Forecasting] Calling: ' + dataCheckUrl);
                        const dataCheck = await fetch(dataCheckUrl)
                            .then(r => r.json());
                        console.log('[Forecasting] Data check response:', dataCheck);
                        
                        if (!dataCheck.success || !dataCheck.canForecast) {
                            console.log('Insufficient data for forecasting');
                            return;
                        }

                        // Fetch guest count forecast
                        const guestUrl = baseUrl + '?action=guestForecast&days=7';
                        console.log('[Forecasting] Calling: ' + guestUrl);
                        const guestForecast = await fetch(guestUrl)
                            .then(r => r.json());
                        console.log('[Forecasting] Guest forecast response:', guestForecast);
                        
                        if (guestForecast.success && guestForecast.forecasts && guestForecast.forecasts.length > 0) {
                            const avgGuests = Math.round(
                                guestForecast.forecasts.reduce((sum, f) => sum + (f.predictedGuests || 0), 0) / guestForecast.forecasts.length
                            );
                            const guestRealtimeSuffix = guestForecast.dataCutoffTime
                                ? (' | Đến: ' + new Date(guestForecast.dataCutoffTime).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' }))
                                : '';
                            const guestRealtimeQuality = (guestForecast.dayProgress !== undefined && guestForecast.realtimeConfidencePenalty !== undefined)
                                ? (' | Tiến độ ngày: ' + Math.round((guestForecast.dayProgress || 0) * 100) + '% | Phạt: -' + (guestForecast.realtimeConfidencePenalty || 0))
                                : '';
                            document.getElementById('forecastGuests').textContent = avgGuests + ' khách';
                            document.getElementById('guestForecastDetail').textContent = 
                                'TB ' + Math.min(...guestForecast.forecasts.map(f => f.predictedGuests || 0)) + ' - ' + 
                                Math.max(...guestForecast.forecasts.map(f => f.predictedGuests || 0)) + ' khách' +
                                guestRealtimeSuffix + guestRealtimeQuality;
                            
                            // Update confidence
                            const avgConfidence = Math.round(
                                guestForecast.forecasts.reduce((sum, f) => sum + (f.confidence || 0), 0) / guestForecast.forecasts.length
                            );
                            document.getElementById('guestConfidence').textContent = avgConfidence + '%';
                            document.querySelector('#guestConfidence').previousElementSibling.style.width = avgConfidence + '%';
                        }

                        // Fetch revenue forecast
                        const revenueUrl = baseUrl + '?action=revenueForecast&days=7';
                        console.log('[Forecasting] Calling: ' + revenueUrl);
                        const revenueForecast = await fetch(revenueUrl)
                            .then(r => r.json());
                        console.log('[Forecasting] Revenue forecast response:', revenueForecast);
                        
                        if (revenueForecast.success && revenueForecast.forecasts && revenueForecast.forecasts.length > 0) {
                            const avgRevenue = Math.round(
                                revenueForecast.forecasts.reduce((sum, f) => sum + (f.predictedRevenue || 0), 0) / revenueForecast.forecasts.length / 1000000
                            );
                            const revenueRealtimeSuffix = revenueForecast.dataCutoffTime
                                ? (' | Đến: ' + new Date(revenueForecast.dataCutoffTime).toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' }))
                                : '';
                            const revenueRealtimeQuality = (revenueForecast.dayProgress !== undefined && revenueForecast.realtimeConfidencePenalty !== undefined)
                                ? (' | Tiến độ ngày: ' + Math.round((revenueForecast.dayProgress || 0) * 100) + '% | Phạt: -' + (revenueForecast.realtimeConfidencePenalty || 0))
                                : '';
                            document.getElementById('forecastRevenue').textContent = avgRevenue + 'M';
                            
                            const minRev = Math.min(...revenueForecast.forecasts.map(f => f.predictedRevenue || 0)) / 1000000;
                            const maxRev = Math.max(...revenueForecast.forecasts.map(f => f.predictedRevenue || 0)) / 1000000;
                            document.getElementById('revenueForecastDetail').textContent = 
                                Math.round(minRev) + 'M - ' + Math.round(maxRev) + 'M' +
                                revenueRealtimeSuffix + revenueRealtimeQuality;
                            
                            // Update confidence
                            const avgConfidence = Math.round(
                                revenueForecast.forecasts.reduce((sum, f) => sum + (f.confidence || 0), 0) / revenueForecast.forecasts.length
                            );
                            document.getElementById('revenueConfidence').textContent = avgConfidence + '%';
                            document.querySelector('#revenueConfidence').previousElementSibling.style.width = avgConfidence + '%';
                        }
                    } catch (error) {
                        console.error('Error loading forecasts:', error);
                    }
                }

                function filterZone(zone) {
                    document.querySelectorAll('.zone-tab').forEach(btn => {
                        btn.classList.remove('active', 'border-primary', 'text-primary');
                        btn.classList.add('border-transparent', 'text-stone-500');
                    });
                    event.target.classList.add('active', 'border-primary', 'text-primary');
                    event.target.classList.remove('border-transparent', 'text-stone-500');
                    console.log('Filter by zone:', zone);
                }

                function exportData() {
                    console.log('Exporting data...');
                }
            </script>
        </main>
</body>
</html>
