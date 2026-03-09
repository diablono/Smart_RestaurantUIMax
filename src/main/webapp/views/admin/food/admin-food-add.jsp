<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi">
<head>
    <meta charset="utf-8"/>
    <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
    <title>Thêm món ăn - Vesper</title>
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
        <div class="mb-8 flex items-center justify-between">
            <div>
                <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Thêm món ăn mới</h2>
                <p class="mt-2 text-stone-500 text-sm">Có hỗ trợ upload ảnh món ăn khi tạo</p>
            </div>
            <a href="${pageContext.request.contextPath}/admin/food" class="px-4 py-2 rounded-lg border border-stone-300 dark:border-stone-700 text-sm">Quay lại</a>
        </div>

        <c:if test="${not empty param.error}">
            <div class="mb-6 px-4 py-3 rounded-xl border border-red-300 bg-red-100/70 text-red-800 text-sm">${param.error}</div>
        </c:if>

        <div class="max-w-3xl glass-card bg-white dark:bg-card-dark rounded-3xl p-8">
            <form method="post" action="${pageContext.request.contextPath}/admin/food/add" enctype="multipart/form-data" class="space-y-5">
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Tên món ăn</label>
                    <input type="text" name="name" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                </div>
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Giá bán</label>
                    <input type="number" step="0.01" min="0" name="price" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                </div>
                <div>
                    <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Ảnh món ăn</label>
                    <input id="imageFile" type="file" name="imageFile" accept="image/*" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                </div>
                <div>
                    <img id="preview" src="${pageContext.request.contextPath}/assets/images/pizza.jpg" alt="preview" class="w-40 h-40 rounded-xl object-cover border border-stone-200 dark:border-stone-800">
                </div>
                <button type="submit" class="w-full py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">Lưu món ăn</button>
            </form>
        </div>
    </main>

    <script>
        document.getElementById('imageFile').addEventListener('change', function (event) {
            const file = event.target.files && event.target.files[0];
            if (!file) {
                return;
            }
            const reader = new FileReader();
            reader.onload = function (e) {
                document.getElementById('preview').src = e.target.result;
            };
            reader.readAsDataURL(file);
        });
    </script>
</body>
</html>
