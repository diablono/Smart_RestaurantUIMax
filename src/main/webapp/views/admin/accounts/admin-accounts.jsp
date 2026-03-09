<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi"><head>
        <meta charset="utf-8"/>
        <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
        <title>Quản lí Tài khoản - Vesper</title>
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
            <header class="mb-10">
                <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Quản lí Tài khoản</h2>
                <div class="flex items-center gap-2 mt-3 text-stone-500 dark:text-stone-400 text-sm">
                    <span class="w-2 h-2 rounded-full bg-green-500 shadow-[0_0_8px_rgba(34,197,94,0.6)]"></span>
                    Vesper Executive Suite
                </div>
            </header>
            
            <c:if test="${param.success == 'created'}">
                <div class="mb-6 rounded-xl border border-emerald-500/40 bg-emerald-500/10 px-4 py-3 text-emerald-400">
                    Tạo tài khoản staff thành công.
                </div>
            </c:if>

            <c:if test="${not empty error}">
                <div class="mb-6 rounded-xl border border-red-500/40 bg-red-500/10 px-4 py-3 text-red-400">
                    ${error}
                </div>
            </c:if>

            <div class="grid grid-cols-1 gap-6 xl:grid-cols-3">
                <div class="glass-card bg-white dark:bg-card-dark p-6 rounded-2xl xl:col-span-1">
                    <h3 class="font-display text-2xl text-stone-900 dark:text-stone-100 mb-4">Tạo Tài Khoản Staff</h3>
                    <form method="post" action="${pageContext.request.contextPath}/admin/accounts" class="space-y-4">
                        <div>
                            <label class="block text-sm mb-1 text-stone-600 dark:text-stone-300">Username</label>
                            <input required name="username" value="${formUsername}" type="text" class="w-full rounded-xl border border-stone-300 dark:border-stone-700 bg-white/80 dark:bg-black/30 px-3 py-2" />
                        </div>
                        <div>
                            <label class="block text-sm mb-1 text-stone-600 dark:text-stone-300">Mật khẩu</label>
                            <input required name="password" minlength="6" type="password" class="w-full rounded-xl border border-stone-300 dark:border-stone-700 bg-white/80 dark:bg-black/30 px-3 py-2" />
                        </div>
                        <div>
                            <label class="block text-sm mb-1 text-stone-600 dark:text-stone-300">Email (không bắt buộc)</label>
                            <input name="email" value="${formEmail}" type="email" class="w-full rounded-xl border border-stone-300 dark:border-stone-700 bg-white/80 dark:bg-black/30 px-3 py-2" />
                        </div>
                        <button type="submit" class="w-full rounded-xl bg-primary text-black font-semibold py-2.5 hover:brightness-110 transition">
                            Thêm Tài Khoản STAFF
                        </button>
                    </form>
                </div>

                <div class="glass-card bg-white dark:bg-card-dark p-6 rounded-2xl xl:col-span-2">
                    <h3 class="font-display text-2xl text-stone-900 dark:text-stone-100 mb-4">Danh Sách Staff</h3>
                    <div class="overflow-x-auto rounded-xl border border-stone-200 dark:border-stone-800">
                        <table class="min-w-full text-sm">
                            <thead class="bg-stone-100 dark:bg-stone-900/60 text-stone-600 dark:text-stone-300">
                                <tr>
                                    <th class="px-4 py-3 text-left">ID</th>
                                    <th class="px-4 py-3 text-left">Username</th>
                                    <th class="px-4 py-3 text-left">Email</th>
                                    <th class="px-4 py-3 text-left">Role</th>
                                    <th class="px-4 py-3 text-left">Status</th>
                                </tr>
                            </thead>
                            <tbody>
                                <c:forEach var="u" items="${staffAccounts}">
                                    <tr class="border-t border-stone-200 dark:border-stone-800">
                                        <td class="px-4 py-3">${u.userId}</td>
                                        <td class="px-4 py-3">${u.username}</td>
                                        <td class="px-4 py-3">
                                            <c:out value="${empty u.email ? '-' : u.email}"/>
                                        </td>
                                        <td class="px-4 py-3">${u.role}</td>
                                        <td class="px-4 py-3">${u.status}</td>
                                    </tr>
                                </c:forEach>
                                <c:if test="${empty staffAccounts}">
                                    <tr>
                                        <td colspan="5" class="px-4 py-6 text-center text-stone-500">Chưa có tài khoản staff.</td>
                                    </tr>
                                </c:if>
                            </tbody>
                        </table>
                    </div>
                </div>
            </div>
        </main>
    </body>
</html>
