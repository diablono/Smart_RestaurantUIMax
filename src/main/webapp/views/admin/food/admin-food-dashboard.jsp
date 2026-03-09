<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<!DOCTYPE html>
<html class="dark" lang="vi">
<head>
    <meta charset="utf-8"/>
    <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
    <title>Quản lí Thực đơn - Vesper</title>
    <script src="https://cdn.tailwindcss.com?plugins=forms,typography"></script>
    <link href="https://fonts.googleapis.com" rel="preconnect"/>
    <link crossorigin="" href="https://fonts.gstatic.com" rel="preconnect"/>
    <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:ital,wght@0,400;0,700;1,400&amp;family=Inter:wght@300;400;500;600&amp;family=Material+Icons+Round&amp;display=swap" rel="stylesheet"/>
    <style type="text/tailwindcss">
        @layer base {
            body { font-family: 'Inter', sans-serif; }
        }
        @layer components {
            .font-display { font-family: 'Playfair Display', serif; }
            .glass-card {
                background: rgba(22, 22, 22, 0.7);
                backdrop-filter: blur(10px);
                border: 1px solid rgba(212, 175, 55, 0.1);
            }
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
        <div class="mb-8 flex items-center justify-between flex-wrap gap-4">
            <div>
                <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Quản lí Thực đơn</h2>
                <p class="mt-2 text-stone-500 text-sm">CRUD đầy đủ món ăn (giống luồng MonAn)</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/food/add" class="flex items-center gap-2 px-6 py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">
                <span class="material-icons-round">add</span>
                Thêm Món Mới
            </a>
        </div>

        <c:if test="${not empty successMessage}">
            <div class="mb-6 px-4 py-3 rounded-xl border border-green-300 bg-green-100/70 text-green-800 text-sm">${successMessage}</div>
        </c:if>
        <c:if test="${not empty errorMessage}">
            <div class="mb-6 px-4 py-3 rounded-xl border border-red-300 bg-red-100/70 text-red-800 text-sm">${errorMessage}</div>
        </c:if>

        <div class="glass-card bg-white dark:bg-card-dark rounded-3xl overflow-hidden">
            <table class="w-full">
                <thead class="bg-stone-50 dark:bg-stone-900/50 border-b border-stone-200 dark:border-stone-800">
                    <tr>
                        <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Ảnh</th>
                        <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Tên món</th>
                        <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Giá</th>
                        <th class="px-6 py-4 text-center text-xs font-bold uppercase tracking-wider text-stone-500">Thao tác</th>
                    </tr>
                </thead>
                <tbody class="divide-y divide-stone-200 dark:divide-stone-800">
                    <c:choose>
                        <c:when test="${not empty foods}">
                            <c:forEach var="food" items="${foods}">
                                <tr class="hover:bg-stone-50 dark:hover:bg-stone-900/30 transition-colors">
                                    <td class="px-6 py-4">
                                        <img src="${pageContext.request.contextPath}/${food.image}" alt="${fn:escapeXml(food.name)}" class="w-16 h-16 rounded-lg object-cover" onerror="this.src='${pageContext.request.contextPath}/assets/images/pizza.jpg'">
                                    </td>
                                    <td class="px-6 py-4">
                                        <p class="font-display font-bold text-lg dark:text-stone-100">${food.name}</p>
                                        <p class="text-xs text-stone-500">ID: ${food.id}</p>
                                    </td>
                                    <td class="px-6 py-4">
                                        <p class="font-display font-bold text-lg text-primary">${food.price}</p>
                                    </td>
                                    <td class="px-6 py-4 text-center">
                                        <div class="flex items-center justify-center gap-3">
                                            <button type="button" class="text-primary hover:text-primary/80" data-id="${food.id}" onclick="openEditModalByButton(this)">
                                                <span class="material-icons-round">edit</span>
                                            </button>
                                            <form method="post" action="${pageContext.request.contextPath}/admin/food/delete" onsubmit="return confirm('Bạn chắc chắn muốn xóa món này?');" class="inline-block">
                                                <input type="hidden" name="id" value="${food.id}">
                                                <button type="submit" class="text-red-500 hover:text-red-400">
                                                    <span class="material-icons-round">delete</span>
                                                </button>
                                            </form>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:when>
                        <c:otherwise>
                            <tr>
                                <td colspan="4" class="px-6 py-10 text-center text-stone-500">Chưa có món ăn nào.</td>
                            </tr>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </div>
    </main>

    <div id="editModal" class="fixed inset-0 bg-black/60 backdrop-blur-sm hidden items-center justify-center z-50" onclick="closeEditModal()">
        <div class="bg-white dark:bg-card-dark rounded-3xl p-8 max-w-xl w-full mx-4 shadow-2xl" onclick="event.stopPropagation()">
            <div class="flex justify-between items-center mb-6">
                <h3 class="text-3xl font-display font-bold dark:text-stone-100" style="font-style: italic; color: #D4AF37;">Chỉnh sửa món ăn</h3>
                <button type="button" onclick="closeEditModal()" class="text-stone-400 hover:text-stone-600">
                    <span class="material-icons-round text-3xl">close</span>
                </button>
            </div>

            <form method="post" action="${pageContext.request.contextPath}/admin/food/update" enctype="multipart/form-data" class="space-y-5">
                <input type="hidden" id="editId" name="id">
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Tên món ăn</label>
                    <input id="editName" type="text" name="name" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                </div>
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Giá</label>
                    <input id="editPrice" type="number" step="0.01" min="0" name="price" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                </div>
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Đổi ảnh (tuỳ chọn)</label>
                    <input type="file" name="imageFile" accept="image/*" class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                </div>
                <button type="submit" class="w-full py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">Lưu thay đổi</button>
            </form>
        </div>
    </div>

    <script>
        const contextPath = '${pageContext.request.contextPath}';

        function openEditModalByButton(button) {
            const id = button.getAttribute('data-id');
            openEditModal(id);
        }

        async function openEditModal(id) {
            try {
                const response = await fetch(contextPath + '/api/food/' + id);
                if (!response.ok) {
                    return;
                }

                const food = await response.json();
                document.getElementById('editId').value = food.id || '';
                document.getElementById('editName').value = food.name || '';
                document.getElementById('editPrice').value = food.price || '';

                const modal = document.getElementById('editModal');
                modal.classList.remove('hidden');
                modal.classList.add('flex');
            } catch (error) {
                console.error(error);
            }
        }

        function closeEditModal() {
            const modal = document.getElementById('editModal');
            modal.classList.add('hidden');
            modal.classList.remove('flex');
        }

        (function subscribeMenuEvents() {
            const source = new EventSource(contextPath + '/events/menu');
            source.addEventListener('changed', function () {
                window.location.reload();
            });
        })();
    </script>
</body>
</html>
