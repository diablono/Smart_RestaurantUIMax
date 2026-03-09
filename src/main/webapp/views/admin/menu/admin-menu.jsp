<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<!DOCTYPE html>
<html class="dark" lang="vi"><head>
        <meta charset="utf-8"/>
        <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
        <title>Quản lí Thực đơn - Vesper</title>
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
                .upload-zone {
                    border: 2px dashed rgba(212, 175, 55, 0.35);
                    transition: all 0.2s ease;
                }
                .upload-zone.active {
                    border-color: #D4AF37;
                    background: rgba(212, 175, 55, 0.08);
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
            <header class="mb-8 flex justify-between items-center gap-4 flex-wrap">
                <div>
                    <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Quản lí Thực đơn</h2>
                    <p class="mt-2 text-stone-500 text-sm">Thiết kế theo phong cách addFood, giữ nguyên chức năng quản trị hiện có</p>
                </div>
                <div class="flex items-center gap-3 flex-wrap">
                    <form method="get" action="${pageContext.request.contextPath}/admin/menu" class="relative">
                        <input name="q" value="${fn:escapeXml(keyword)}" type="text" placeholder="Tìm tên món..." class="w-72 px-4 py-3 pl-10 bg-white dark:bg-card-dark border border-stone-200 dark:border-stone-800 rounded-xl text-sm focus:outline-none focus:border-primary">
                        <input type="hidden" name="status" value="${selectedStatus}">
                        <span class="material-icons-round absolute left-3 top-3 text-stone-400 text-xl">search</span>
                    </form>
                    <a href="#createFormCard" class="flex items-center gap-2 px-6 py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">
                        <span class="material-icons-round">add</span>
                        Tạo Món Mới
                    </a>
                </div>
            </header>

            <c:if test="${not empty successMessage}">
                <div class="mb-6 px-4 py-3 rounded-xl border border-green-300 bg-green-100/70 text-green-800 text-sm">${successMessage}</div>
            </c:if>
            <c:if test="${not empty errorMessage}">
                <div class="mb-6 px-4 py-3 rounded-xl border border-red-300 bg-red-100/70 text-red-800 text-sm">${errorMessage}</div>
            </c:if>

            <div class="mb-8 flex gap-2 border-b border-stone-200 dark:border-stone-800">
                <a href="${pageContext.request.contextPath}/admin/menu?q=${fn:escapeXml(keyword)}&status=ALL" class="px-6 py-3 font-medium text-sm border-b-2 ${selectedStatus == 'ALL' ? 'border-primary text-primary' : 'border-transparent text-stone-500 hover:text-primary'}">Tất cả</a>
                <a href="${pageContext.request.contextPath}/admin/menu?q=${fn:escapeXml(keyword)}&status=AVAILABLE" class="px-6 py-3 font-medium text-sm border-b-2 ${selectedStatus == 'AVAILABLE' ? 'border-primary text-primary' : 'border-transparent text-stone-500 hover:text-primary'}">Đang bán</a>
                <a href="${pageContext.request.contextPath}/admin/menu?q=${fn:escapeXml(keyword)}&status=UNAVAILABLE" class="px-6 py-3 font-medium text-sm border-b-2 ${selectedStatus == 'UNAVAILABLE' ? 'border-primary text-primary' : 'border-transparent text-stone-500 hover:text-primary'}">Ngưng bán</a>
            </div>

            <section class="grid grid-cols-1 xl:grid-cols-[1.35fr_0.8fr] gap-6 mb-8">
                <div id="createFormCard" class="glass-card bg-white dark:bg-card-dark rounded-3xl p-7">
                    <div class="mb-6">
                        <h3 class="text-3xl font-display font-bold text-primary" style="font-style: italic;">Thêm món mới</h3>
                        <p class="text-sm text-stone-500 mt-2">Điền thông tin món ăn, kéo-thả ảnh để xem trước trước khi lưu.</p>
                    </div>

                    <form id="createForm" method="post" action="${pageContext.request.contextPath}/admin/menu" enctype="multipart/form-data" class="space-y-5">
                        <input type="hidden" name="action" value="create">

                        <div>
                            <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Tên món ăn</label>
                            <input id="createName" type="text" name="name" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary" placeholder="Ví dụ: Bò bít tết sốt tiêu đen">
                        </div>

                        <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
                            <div>
                                <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Giá bán</label>
                                <input id="createPrice" type="number" step="0.01" min="0" name="price" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary" placeholder="0">
                            </div>
                            <div>
                                <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Trạng thái</label>
                                <select id="createStatus" name="status" class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                                    <option value="AVAILABLE">AVAILABLE</option>
                                    <option value="UNAVAILABLE">UNAVAILABLE</option>
                                </select>
                            </div>
                        </div>

                        <div>
                            <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Ảnh món ăn (tùy chọn)</label>
                            <input id="createImageInput" type="file" name="imageFile" accept="image/*" class="hidden">
                            <label for="createImageInput" id="createUploadZone" class="upload-zone block rounded-2xl px-5 py-9 cursor-pointer text-center bg-stone-50 dark:bg-stone-900">
                                <span class="material-icons-round text-4xl text-primary">cloud_upload</span>
                                <p class="mt-2 text-sm font-semibold text-stone-700 dark:text-stone-200">Kéo ảnh vào đây hoặc bấm để chọn file</p>
                                <p class="text-xs text-stone-500 mt-1">Hỗ trợ JPG, PNG, WEBP, GIF</p>
                                <p id="createFileName" class="text-xs text-primary mt-3"></p>
                            </label>
                        </div>

                        <button type="submit" class="w-full py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">Lưu món mới</button>
                    </form>
                </div>

                <aside class="glass-card bg-white dark:bg-card-dark rounded-3xl p-6 h-fit xl:sticky xl:top-6">
                    <p class="text-xs uppercase tracking-[0.2em] text-stone-500 mb-3">Live Preview</p>
                    <div class="rounded-2xl overflow-hidden border border-stone-200 dark:border-stone-800 bg-stone-100 dark:bg-stone-900">
                        <img id="previewImage" src="${pageContext.request.contextPath}/assets/images/pizza.jpg" alt="Preview" class="w-full h-64 object-cover">
                    </div>
                    <div class="mt-5 space-y-3">
                        <h4 id="previewName" class="font-display text-3xl font-bold text-stone-900 dark:text-stone-100">Tên món sẽ hiển thị tại đây</h4>
                        <p id="previewPrice" class="text-primary font-display text-2xl font-bold">0 ₫</p>
                        <span id="previewStatus" class="inline-flex px-3 py-1 rounded-full text-xs font-bold border bg-green-500/10 text-green-500 border-green-500/20">AVAILABLE</span>
                    </div>
                </aside>
            </section>

            <div class="glass-card bg-white dark:bg-card-dark rounded-3xl overflow-hidden">
                <div class="px-6 py-4 border-b border-stone-200 dark:border-stone-800 flex items-center justify-between gap-3">
                    <h3 class="font-display text-2xl font-bold text-stone-900 dark:text-stone-100">Danh sách món ăn</h3>
                    <p class="text-xs text-stone-500">Có thể chỉnh sửa hoặc xóa trực tiếp từng món</p>
                </div>
                <table class="w-full">
                    <thead class="bg-stone-50 dark:bg-stone-900/50 border-b border-stone-200 dark:border-stone-800">
                        <tr>
                            <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Hình ảnh</th>
                            <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Tên món ăn</th>
                            <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Trạng thái</th>
                            <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Giá bán</th>
                            <th class="px-6 py-4 text-center text-xs font-bold uppercase tracking-wider text-stone-500">Thao tác</th>
                        </tr>
                    </thead>
                    <tbody class="divide-y divide-stone-200 dark:divide-stone-800">
                        <c:choose>
                            <c:when test="${not empty menuItems}">
                                <c:forEach var="item" items="${menuItems}">
                                    <tr class="hover:bg-stone-50 dark:hover:bg-stone-900/30 transition-colors">
                                        <td class="px-6 py-4">
                                            <img
                                                src="${pageContext.request.contextPath}/menu-image/${item.menuItemId}?v=${item.menuItemId}"
                                                alt="${fn:escapeXml(item.name)}"
                                                class="w-16 h-16 rounded-lg object-cover"
                                                onerror="this.src='${pageContext.request.contextPath}/assets/images/pizza.jpg'">
                                        </td>
                                        <td class="px-6 py-4">
                                            <p class="font-display font-bold text-lg dark:text-stone-100">${item.name}</p>
                                            <p class="text-xs text-stone-500">Mã: MENU-${item.menuItemId}</p>
                                        </td>
                                        <td class="px-6 py-4">
                                            <span class="px-3 py-1 rounded-full text-xs font-bold border ${item.status == 'AVAILABLE' ? 'bg-green-500/10 text-green-500 border-green-500/20' : 'bg-red-500/10 text-red-500 border-red-500/20'}">${item.status}</span>
                                        </td>
                                        <td class="px-6 py-4">
                                            <p class="font-display font-bold text-lg text-primary">
                                                <fmt:formatNumber value="${item.price}" type="number" groupingUsed="true" maxFractionDigits="0" /> ₫
                                            </p>
                                        </td>
                                        <td class="px-6 py-4 text-center">
                                            <div class="flex items-center justify-center gap-3">
                                                <button
                                                    type="button"
                                                    class="text-primary hover:text-primary/80"
                                                    data-id="${item.menuItemId}"
                                                    data-name="${fn:escapeXml(item.name)}"
                                                    data-price="${item.price}"
                                                    data-status="${item.status}"
                                                    onclick="openEditModal(this)">
                                                    <span class="material-icons-round">edit</span>
                                                </button>
                                                <form method="post" action="${pageContext.request.contextPath}/admin/menu" onsubmit="return confirm('Bạn chắc chắn muốn xóa món này?');" class="inline-block">
                                                    <input type="hidden" name="action" value="delete">
                                                    <input type="hidden" name="id" value="${item.menuItemId}">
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
                                    <td colspan="5" class="px-6 py-10 text-center text-stone-500">Không có món ăn nào phù hợp bộ lọc.</td>
                                </tr>
                            </c:otherwise>
                        </c:choose>
                    </tbody>
                </table>
            </div>

            <div id="editModal" class="fixed inset-0 bg-black/60 backdrop-blur-sm hidden items-center justify-center z-50" onclick="closeModal('editModal')">
                <div class="bg-white dark:bg-card-dark rounded-3xl p-8 max-w-xl w-full mx-4 shadow-2xl" onclick="event.stopPropagation()">
                    <div class="flex justify-between items-center mb-6">
                        <h3 class="text-3xl font-display font-bold dark:text-stone-100" style="font-style: italic; color: #D4AF37;">Chỉnh sửa món ăn</h3>
                        <button type="button" onclick="closeModal('editModal')" class="text-stone-400 hover:text-stone-600">
                            <span class="material-icons-round text-3xl">close</span>
                        </button>
                    </div>

                    <form method="post" action="${pageContext.request.contextPath}/admin/menu" enctype="multipart/form-data" class="space-y-5">
                        <input type="hidden" name="action" value="update">
                        <input type="hidden" id="editId" name="id">
                        <div>
                            <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Tên món ăn</label>
                            <input id="editName" type="text" name="name" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                        </div>
                        <div>
                            <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Giá bán</label>
                            <input id="editPrice" type="number" step="0.01" min="0" name="price" required class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                        </div>
                        <div>
                            <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Trạng thái</label>
                            <select id="editStatus" name="status" class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                                <option value="AVAILABLE">AVAILABLE</option>
                                <option value="UNAVAILABLE">UNAVAILABLE</option>
                            </select>
                        </div>
                        <div>
                            <label class="block text-xs font-bold uppercase tracking-wider text-stone-500 mb-2">Cập nhật ảnh (tùy chọn)</label>
                            <input type="file" name="imageFile" accept="image/*" class="w-full px-4 py-3 bg-stone-50 dark:bg-stone-900 border border-stone-200 dark:border-stone-800 rounded-xl focus:outline-none focus:border-primary">
                        </div>
                        <button type="submit" class="w-full py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">Lưu thay đổi</button>
                    </form>
                </div>
            </div>

            <script>
                const contextPath = '${pageContext.request.contextPath}';
                const createNameInput = document.getElementById('createName');
                const createPriceInput = document.getElementById('createPrice');
                const createStatusSelect = document.getElementById('createStatus');
                const createImageInput = document.getElementById('createImageInput');
                const createUploadZone = document.getElementById('createUploadZone');
                const createFileName = document.getElementById('createFileName');

                const previewImage = document.getElementById('previewImage');
                const previewName = document.getElementById('previewName');
                const previewPrice = document.getElementById('previewPrice');
                const previewStatus = document.getElementById('previewStatus');

                const fallbackImage = contextPath + '/assets/images/pizza.jpg';

                function formatCurrency(value) {
                    const num = Number(value);
                    const formatter = new Intl.NumberFormat('vi-VN', {
                        style: 'currency',
                        currency: 'VND',
                        maximumFractionDigits: 0
                    });
                    if (!Number.isFinite(num)) {
                        return formatter.format(0);
                    }
                    return formatter.format(num);
                }

                function updatePreviewStatus(status) {
                    const safeStatus = status || 'AVAILABLE';
                    previewStatus.textContent = safeStatus;
                    if (safeStatus === 'UNAVAILABLE') {
                        previewStatus.className = 'inline-flex px-3 py-1 rounded-full text-xs font-bold border bg-red-500/10 text-red-500 border-red-500/20';
                    } else {
                        previewStatus.className = 'inline-flex px-3 py-1 rounded-full text-xs font-bold border bg-green-500/10 text-green-500 border-green-500/20';
                    }
                }

                function readAndPreviewFile(file) {
                    if (!file) {
                        previewImage.src = fallbackImage;
                        createFileName.textContent = '';
                        return;
                    }

                    createFileName.textContent = 'Đã chọn: ' + file.name;
                    const reader = new FileReader();
                    reader.onload = function (event) {
                        previewImage.src = event.target.result;
                    };
                    reader.readAsDataURL(file);
                }

                function openEditModal(button) {
                    document.getElementById('editId').value = button.getAttribute('data-id') || '';
                    document.getElementById('editName').value = button.getAttribute('data-name') || '';
                    document.getElementById('editPrice').value = button.getAttribute('data-price') || '';
                    document.getElementById('editStatus').value = button.getAttribute('data-status') || 'AVAILABLE';

                    var modal = document.getElementById('editModal');
                    modal.classList.remove('hidden');
                    modal.classList.add('flex');
                }

                function closeModal(id) {
                    var modal = document.getElementById(id);
                    modal.classList.add('hidden');
                    modal.classList.remove('flex');
                }

                if (createNameInput) {
                    createNameInput.addEventListener('input', function () {
                        const nameValue = (this.value || '').trim();
                        previewName.textContent = nameValue || 'Tên món sẽ hiển thị tại đây';
                    });
                }

                if (createPriceInput) {
                    createPriceInput.addEventListener('input', function () {
                        previewPrice.textContent = formatCurrency(this.value);
                    });
                }

                if (createStatusSelect) {
                    createStatusSelect.addEventListener('change', function () {
                        updatePreviewStatus(this.value);
                    });
                }

                if (createImageInput) {
                    createImageInput.addEventListener('change', function () {
                        readAndPreviewFile(this.files && this.files[0]);
                    });
                }

                if (createUploadZone && createImageInput) {
                    ['dragenter', 'dragover'].forEach(function (eventName) {
                        createUploadZone.addEventListener(eventName, function (event) {
                            event.preventDefault();
                            createUploadZone.classList.add('active');
                        });
                    });

                    ['dragleave', 'drop'].forEach(function (eventName) {
                        createUploadZone.addEventListener(eventName, function (event) {
                            event.preventDefault();
                            createUploadZone.classList.remove('active');
                        });
                    });

                    createUploadZone.addEventListener('drop', function (event) {
                        const files = event.dataTransfer && event.dataTransfer.files;
                        if (!files || files.length === 0) {
                            return;
                        }
                        const dataTransfer = new DataTransfer();
                        dataTransfer.items.add(files[0]);
                        createImageInput.files = dataTransfer.files;
                        readAndPreviewFile(files[0]);
                    });
                }

                updatePreviewStatus((createStatusSelect && createStatusSelect.value) || 'AVAILABLE');

                (function subscribeMenuEvents() {
                    var source = new EventSource(contextPath + '/events/menu');
                    source.addEventListener('changed', function () {
                        window.location.reload();
                    });
                })();
            </script>
        </main>
    </body>
</html>
