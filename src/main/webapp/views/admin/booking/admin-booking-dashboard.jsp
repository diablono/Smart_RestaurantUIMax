<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi">
<head>
    <meta charset="utf-8"/>
    <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
    <title>Quản Lý Đặt Bàn - Vesper</title>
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
        <!-- Header -->
        <div class="mb-8">
            <div class="flex justify-between items-center">
                <div>
                    <h1 class="text-3xl font-display font-bold text-slate-900 dark:text-stone-100 mb-2">Sơ Đồ Tầng & Quản Lý Bàn</h1>
                    <p class="text-slate-600 dark:text-stone-400">Theo dõi và quản lý trạng thái bàn real-time</p>
                </div>
                
            <!-- Stats -->
                <div class="flex gap-4">
                    <div class="glass-card rounded-xl p-4 min-w-[120px]">
                        <p class="text-[10px] uppercase tracking-wider text-stone-500 mb-2">Đã Đặt</p>
                        <p class="text-2xl font-bold text-accent-gold">
                                <c:set var="reservedCount" value="0"/>
                                <c:forEach var="table" items="${tables}">
                                    <c:if test="${table.status == 'RESERVED'}">
                                        <c:set var="reservedCount" value="${reservedCount + 1}"/>
                                    </c:if>
                                </c:forEach>
                        ${reservedCount}
                        </p>
                    </div>
                    <div class="glass-card rounded-xl p-4 min-w-[120px]">
                        <p class="text-[10px] uppercase tracking-wider text-stone-500 mb-2">Đang Dùng</p>
                        <p class="text-2xl font-bold text-green-500">
                            <c:set var="occupiedCount" value="0"/>
                            <c:forEach var="table" items="${tables}">
                                <c:if test="${table.status == 'OCCUPIED'}">
                                    <c:set var="occupiedCount" value="${occupiedCount + 1}"/>
                                </c:if>
                            </c:forEach>
                            ${occupiedCount}
                        </p>
                    </div>
                    <div class="glass-card rounded-xl p-4 min-w-[120px]">
                        <p class="text-[10px] uppercase tracking-wider text-stone-500 mb-2">Trống</p>
                        <p class="text-2xl font-bold text-stone-100">
                            <c:set var="availableCount" value="0"/>
                            <c:forEach var="table" items="${tables}">
                                <c:if test="${table.status == 'AVAILABLE'}">
                                    <c:set var="availableCount" value="${availableCount + 1}"/>
                                </c:if>
                            </c:forEach>
                            ${availableCount}
                        </p>
                    </div>
                </div>
            </div>
        </div>

        <c:if test="${param.success == 'dining_completed'}">
            <div class="mb-6 rounded-lg border border-green-500/50 bg-green-500/10 px-4 py-3 text-green-300">
                Đã kết thúc phiên ăn và trả bàn về trạng thái trống để tiếp tục kinh doanh.
            </div>
        </c:if>
        <c:if test="${param.error == 'complete_dining_failed'}">
            <div class="mb-6 rounded-lg border border-red-500/50 bg-red-500/10 px-4 py-3 text-red-300">
                Không thể kết thúc bàn. Vui lòng thử lại hoặc kiểm tra dữ liệu bàn/đặt bàn.
            </div>
        </c:if>
        <c:if test="${param.error == 'missing_table_id' || param.error == 'invalid_table_id'}">
            <div class="mb-6 rounded-lg border border-red-500/50 bg-red-500/10 px-4 py-3 text-red-300">
                Thiếu hoặc sai mã bàn khi thực hiện thao tác kết thúc bàn.
            </div>
        </c:if>

        <!-- Floor Plan -->
        <div class="glass-card rounded-xl p-6">
            <!-- Zone Tabs -->
            <div class="flex border-b border-stone-700 mb-8">
                <button class="zone-tab active flex-1 py-4 bg-transparent border-0 border-b-2 border-accent-gold text-accent-gold font-semibold cursor-pointer" data-zone="all">
                    Tất Cả Khu Vực
                </button>
                <button class="zone-tab flex-1 py-4 bg-transparent border-0 border-b-2 border-transparent text-stone-500 cursor-pointer hover:text-stone-100 transition-colors" data-zone="Khu Vực Cửa Sổ">
                    Khu Vực Cửa Sổ
                </button>
                <button class="zone-tab flex-1 py-4 bg-transparent border-0 border-b-2 border-transparent text-stone-500 cursor-pointer hover:text-stone-100 transition-colors" data-zone="Khu Vườn Nhiệt Đới">
                    Khu Vườn Nhiệt Đời
                </button>
                <button class="zone-tab flex-1 py-4 bg-transparent border-0 border-b-2 border-transparent text-stone-500 cursor-pointer hover:text-stone-100 transition-colors" data-zone="Khu Vực VIP">
                    Khu Vực VIP
                </button>
            </div>
            <!-- Tables Grid -->
            <div class="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 xl:grid-cols-6 gap-4">
                <c:forEach var="table" items="${tables}">
                    <div class="table-card ${table.status} p-5 rounded-lg border-2 border-stone-700 bg-black/20 cursor-pointer transition-all hover:border-accent-gold/50" data-zone="${table.area}">
                        
                        <!-- Table Number -->
                        <div class="flex justify-between items-start mb-3">
                            <div>
                                <p class="text-2xl font-bold font-display text-stone-100">
                                    Bàn ${table.tableId}
                                </p>
                                <p class="text-[11px] text-stone-500 uppercase tracking-wide">
                                    ${table.capacity} người
                                </p>
                            </div>
                                
                                <!-- Status Badge -->
                                <c:choose>
                                    <c:when test="${table.status == 'AVAILABLE'}">
                                        <span class="px-2 py-1 bg-green-500/20 border border-green-500/50 text-green-400 text-[10px] font-semibold rounded-full uppercase tracking-wide">Trống</span>
                                    </c:when>
                                    <c:when test="${table.status == 'RESERVED'}">
                                        <span class="px-2 py-1 bg-yellow-500/20 border border-yellow-500/50 text-yellow-400 text-[10px] font-semibold rounded-full uppercase tracking-wide">Đã Đặt</span>
                                    </c:when>
                                    <c:when test="${table.status == 'OCCUPIED'}">
                                        <span class="px-2 py-1 bg-red-500/20 border border-red-500/50 text-red-400 text-[10px] font-semibold rounded-full uppercase tracking-wide">Đang Dùng</span>
                                    </c:when>
                                </c:choose>
                                </div>

                            <!-- Area -->
                            <p class="text-[10px] text-stone-500 mb-4 flex items-center gap-1">
                                <span class="material-icons-round text-xs">location_on</span>
                                ${table.area}
                            </p>

                            <!-- Admin Actions -->
                            <div class="flex gap-2">
                                <button onclick="updateTableStatus(${table.tableId}, 'AVAILABLE')" 
                                        class="flex-1 py-2 px-3 bg-transparent border border-stone-700 text-stone-300 text-[10px] rounded hover:bg-accent-gold/10 hover:border-accent-gold transition-all">
                                    Trống
                                </button>
                                <button onclick="updateTableStatus(${table.tableId}, 'OCCUPIED')" 
                                        class="flex-1 py-2 px-3 bg-accent-gold/20 border border-accent-gold text-accent-gold text-[10px] rounded hover:bg-accent-gold hover:text-black transition-all font-medium">
                                    Đang Dùng
                                </button>
                            </div>
                            <c:if test="${table.status == 'OCCUPIED'}">
                                <div class="mt-2">
                                    <button onclick="completeDining(${table.tableId})"
                                            class="w-full py-2 px-3 bg-green-600/20 border border-green-500 text-green-300 text-[10px] rounded hover:bg-green-500 hover:text-black transition-all font-semibold">
                                        Kết thúc bàn
                                    </button>
                                </div>
                            </c:if>
                        </div>
                    </c:forEach>
                </div>
            </div>
        </main>

    <script>
        const contextPath = '${pageContext.request.contextPath}';

        document.querySelectorAll('.zone-tab').forEach(tab => {
            tab.addEventListener('click', function() {
                // Update active tab
                document.querySelectorAll('.zone-tab').forEach(t => {
                    t.classList.remove('border-accent-gold', 'text-accent-gold', 'active');
                    t.classList.add('border-transparent', 'text-stone-500');
                });
                this.classList.remove('border-transparent', 'text-stone-500');
                this.classList.add('border-accent-gold', 'text-accent-gold', 'active');
                const zone = this.dataset.zone;
                document.querySelectorAll('.table-card').forEach(card => {
                    if (zone === 'all' || card.dataset.zone === zone) {
                        card.style.display = 'block';
                    } else {
                        card.style.display = 'none';
                    }
                });
            });
        });

        // Update table status
        function updateTableStatus(tableId, status) {
            if (confirm('Bạn có chắc muốn thay đổi trạng thái bàn này?')) {
                const form = document.createElement('form');
                form.method = 'POST';
                form.action = '${pageContext.request.contextPath}/admin/bookings';
                
                const actionInput = document.createElement('input');
                actionInput.type = 'hidden';
                actionInput.name = 'action';
                actionInput.value = 'updateStatus';
                
                const tableIdInput = document.createElement('input');
                tableIdInput.type = 'hidden';
                tableIdInput.name = 'tableId';
                tableIdInput.value = tableId;
                
                const statusInput = document.createElement('input');
                statusInput.type = 'hidden';
                statusInput.name = 'status';
                statusInput.value = status;
                
                form.appendChild(actionInput);
                form.appendChild(tableIdInput);
                form.appendChild(statusInput);
                
                document.body.appendChild(form);
                form.submit();
            }
        }

        function completeDining(tableId) {
            if (confirm('Xác nhận khách đã dùng bữa xong và rời bàn? Bàn sẽ được mở lại để kinh doanh tiếp.')) {
                const form = document.createElement('form');
                form.method = 'POST';
                form.action = '${pageContext.request.contextPath}/admin/bookings';

                const actionInput = document.createElement('input');
                actionInput.type = 'hidden';
                actionInput.name = 'action';
                actionInput.value = 'completeDining';

                const tableIdInput = document.createElement('input');
                tableIdInput.type = 'hidden';
                tableIdInput.name = 'tableId';
                tableIdInput.value = tableId;

                form.appendChild(actionInput);
                form.appendChild(tableIdInput);

                document.body.appendChild(form);
                form.submit();
            }
        }

        // Table card styling based on status
        document.querySelectorAll('.table-card').forEach(card => {
            if (card.classList.contains('AVAILABLE')) {
                card.classList.add('border-green-500/50');
                card.style.background = 'radial-gradient(circle at top left, rgba(34, 197, 94, 0.1), transparent 60%)';
            } else if (card.classList.contains('RESERVED')) {
                card.classList.add('border-yellow-500/50');
                card.style.background = 'radial-gradient(circle at top left, rgba(234, 179, 8, 0.1), transparent 60%)';
            } else if (card.classList.contains('OCCUPIED')) {
                card.classList.add('border-red-500/50');
                card.style.background = 'radial-gradient(circle at top left, rgba(239, 68, 68, 0.1), transparent 60%)';
            }
        });

        (function subscribeBookingEvents() {
            const tableSource = new EventSource(contextPath + '/events/tables');
            const bookingSource = new EventSource(contextPath + '/events/booking');

            const refresh = function () {
                window.location.reload();
            };

            tableSource.addEventListener('changed', refresh);
            bookingSource.addEventListener('changed', refresh);
        })();
    </script>
</body>
</html>
