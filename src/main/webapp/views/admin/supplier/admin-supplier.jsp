<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html class="dark" lang="vi">
<head>
    <meta charset="utf-8"/>
    <meta content="width=device-width, initial-scale=1.0" name="viewport"/>
    <title>Quản Lý Nhà Cung Cấp - Vesper</title>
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
        <header class="mb-10 flex justify-between items-center">
            <div>
                <h2 class="text-5xl font-display font-bold text-stone-900 dark:text-stone-100 tracking-tight">Quản Lý Nhà Cung Cấp</h2>
                <div class="flex items-center gap-2 mt-3 text-stone-500 dark:text-stone-400 text-sm">
                    <span class="w-2 h-2 rounded-full bg-green-500 shadow-[0_0_8px_rgba(34,197,94,0.6)]"></span>
                    Vesper Executive Suite
                </div>
            </div>
            <div class="flex items-center gap-4">
                <div class="relative">
                    <input type="text" id="searchInput" placeholder="Tìm kiếm nhà cung cấp..." 
                           class="w-80 px-4 py-3 pl-10 bg-white dark:bg-card-dark border border-stone-200 dark:border-stone-800 rounded-xl text-sm focus:outline-none focus:border-primary">
                    <span class="material-icons-round absolute left-3 top-3 text-stone-400 text-xl">search</span>
                </div>
                <button onclick="openAddModal()" class="flex items-center gap-2 px-6 py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">
                    <span class="material-icons-round">add</span>
                    Thêm Nhà Cung Cấp
                </button>
            </div>
        </header>

        <!-- Stats Cards -->
        <div class="grid grid-cols-1 md:grid-cols-3 gap-6 mb-8">
            <div class="glass-card rounded-xl p-6">
                <div class="flex items-center justify-between">
                    <div>
                        <p class="text-stone-500 text-sm uppercase tracking-wide mb-2">Tổng Nhà Cung Cấp</p>
                        <p class="text-3xl font-bold text-stone-100" id="totalSuppliers">${stats.totalSuppliers != null ? stats.totalSuppliers : 0}</p>
                    </div>
                    <span class="material-icons-round text-4xl text-primary">local_shipping</span>
                </div>
            </div>
            
            <div class="glass-card rounded-xl p-6">
                <div class="flex items-center justify-between">
                    <div>
                        <p class="text-stone-500 text-sm uppercase tracking-wide mb-2">Đã Chứng Nhận</p>
                        <p class="text-3xl font-bold text-green-500" id="certifiedSuppliers">${stats.certifiedSuppliers != null ? stats.certifiedSuppliers : 0}</p>
                    </div>
                    <span class="material-icons-round text-4xl text-green-500">verified</span>
                </div>
            </div>
            
            <div class="glass-card rounded-xl p-6">
                <div class="flex items-center justify-between">
                    <div>
                        <p class="text-stone-500 text-sm uppercase tracking-wide mb-2">Cần Liên Hệ</p>
                        <p class="text-3xl font-bold text-yellow-500" id="lowStockSuppliers">${stats.suppliersWithLowStock != null ? stats.suppliersWithLowStock : 0}</p>
                    </div>
                    <span class="material-icons-round text-4xl text-yellow-500">warning</span>
                </div>
            </div>
        </div>

        <!-- Suppliers Table -->
        <div class="glass-card bg-white dark:bg-card-dark rounded-3xl overflow-hidden">
            <table class="w-full">
                <thead class="bg-stone-50 dark:bg-stone-900/50 border-b border-stone-200 dark:border-stone-800">
                    <tr>
                        <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">ID</th>
                        <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Tên Nhà Cung Cấp</th>
                        <th class="px-6 py-4 text-left text-xs font-bold uppercase tracking-wider text-stone-500">Chứng Nhận</th>
                        <th class="px-6 py-4 text-center text-xs font-bold uppercase tracking-wider text-stone-500">Thao Tác</th>
                    </tr>
                </thead>
                <tbody id="supplierTableBody" class="divide-y divide-stone-200 dark:divide-stone-800">
                    <c:choose>
                        <c:when test="${empty suppliers}">
                            <tr>
                                <td colspan="4" class="px-6 py-12 text-center text-stone-500">
                                    <span class="material-icons-round text-6xl mb-4 opacity-50">inbox</span>
                                    <p class="text-lg">Chưa có nhà cung cấp nào</p>
                                    <p class="text-sm mt-2">Nhấn "Thêm Nhà Cung Cấp" để bắt đầu</p>
                                </td>
                            </tr>
                        </c:when>
                        <c:otherwise>
                            <c:forEach var="supplier" items="${suppliers}">
                                <tr class="hover:bg-stone-50 dark:hover:bg-stone-900/30 transition-colors" data-supplier-id="${supplier.supplierId}">
                                    <td class="px-6 py-4">
                                        <p class="font-mono text-sm text-stone-500">#${supplier.supplierId}</p>
                                    </td>
                                    <td class="px-6 py-4">
                                        <p class="font-display font-bold text-lg dark:text-stone-100">${supplier.name}</p>
                                    </td>
                                    <td class="px-6 py-4">
                                        <c:choose>
                                            <c:when test="${not empty supplier.certification}">
                                                <span class="px-3 py-1 bg-green-500/10 text-green-500 rounded-full text-xs font-bold border border-green-500/20 flex items-center gap-1 w-fit">
                                                    <span class="material-icons-round text-sm">verified</span>
                                                    ${supplier.certification}
                                                </span>
                                            </c:when>
                                            <c:otherwise>
                                                <span class="px-3 py-1 bg-stone-500/10 text-stone-500 rounded-full text-xs font-bold border border-stone-500/20">
                                                    Chưa chứng nhận
                                                </span>
                                            </c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="px-6 py-4 text-center">
                                        <div class="flex items-center justify-center gap-2">
                                            <button onclick="openEditModal(${supplier.supplierId})" 
                                                    class="text-primary hover:text-primary/80 p-2" 
                                                    title="Chỉnh sửa">
                                                <span class="material-icons-round">edit</span>
                                            </button>
                                            <button onclick="deleteSupplier(${supplier.supplierId})" 
                                                    class="text-red-500 hover:text-red-400 p-2" 
                                                    title="Xóa">
                                                <span class="material-icons-round">delete</span>
                                            </button>
                                        </div>
                                    </td>
                                </tr>
                            </c:forEach>
                        </c:otherwise>
                    </c:choose>
                </tbody>
            </table>
        </div>
    </main>

    <!-- Add/Edit Modal -->
    <div id="supplierModal" class="fixed inset-0 bg-black/70 backdrop-blur-sm z-50 hidden flex items-center justify-center">
        <div class="glass-card rounded-3xl w-full max-w-2xl mx-4 p-8 animate-fade-in">
            <div class="flex justify-between items-center mb-6">
                <h3 class="text-3xl font-display font-bold text-stone-100" id="modalTitle">Thêm Nhà Cung Cấp</h3>
                <button onclick="closeModal()" class="text-stone-400 hover:text-stone-100">
                    <span class="material-icons-round text-3xl">close</span>
                </button>
            </div>
            
            <form id="supplierForm" onsubmit="handleSubmit(event)">
                <input type="hidden" id="supplierId" name="id">
                
                <!-- Supplier Name -->
                <div class="mb-6">
                    <label for="supplierName" class="block text-sm font-bold text-stone-300 mb-2">
                        Tên Nhà Cung Cấp <span class="text-red-500">*</span>
                    </label>
                    <input type="text" 
                           id="supplierName" 
                           name="name" 
                           maxlength="100"
                           required
                           class="w-full px-4 py-3 bg-stone-900 border border-stone-700 rounded-xl text-stone-100 focus:outline-none focus:border-primary"
                           placeholder="Nhập tên nhà cung cấp">
                    <p class="text-xs text-stone-500 mt-1">Tối đa 100 ký tự</p>
                    <p id="nameError" class="text-xs text-red-500 mt-1 hidden"></p>
                </div>
                
                <!-- Certification -->
                <div class="mb-6">
                    <label for="supplierCertification" class="block text-sm font-bold text-stone-300 mb-2">
                        Chứng Nhận
                    </label>
                    <input type="text" 
                           id="supplierCertification" 
                           name="certification" 
                           maxlength="100"
                           class="w-full px-4 py-3 bg-stone-900 border border-stone-700 rounded-xl text-stone-100 focus:outline-none focus:border-primary"
                           placeholder="Ví dụ: ISO 9001, HACCP, Organic...">
                    <p class="text-xs text-stone-500 mt-1">Tùy chọn, tối đa 100 ký tự</p>
                </div>
                
                <!-- Action Buttons -->
                <div class="flex gap-4">
                    <button type="submit" 
                            class="flex-1 px-6 py-3 bg-primary text-black font-bold rounded-xl hover:shadow-lg hover:shadow-primary/20 transition-all">
                        <span id="submitBtnText">Thêm Nhà Cung Cấp</span>
                    </button>
                    <button type="button" 
                            onclick="closeModal()" 
                            class="px-6 py-3 bg-stone-700 text-stone-300 font-bold rounded-xl hover:bg-stone-600 transition-all">
                        Hủy
                    </button>
                </div>
            </form>
        </div>
    </div>

    <script>
        const contextPath = '${pageContext.request.contextPath}';
        let currentEditId = null;

        // Open Add Modal
        function openAddModal() {
            currentEditId = null;
            document.getElementById('modalTitle').textContent = 'Thêm Nhà Cung Cấp';
            document.getElementById('submitBtnText').textContent = 'Thêm Nhà Cung Cấp';
            document.getElementById('supplierForm').reset();
            document.getElementById('supplierId').value = '';
            document.getElementById('supplierModal').classList.remove('hidden');
            document.getElementById('nameError').classList.add('hidden');
        }

        // Open Edit Modal
        function openEditModal(id) {
            currentEditId = id;
            document.getElementById('modalTitle').textContent = 'Chỉnh Sửa Nhà Cung Cấp';
            document.getElementById('submitBtnText').textContent = 'Cập Nhật';
            
            // Fetch supplier data
            fetch(contextPath + '/admin/supplier?action=get&id=' + id)
                .then(response => response.json())
                .then(data => {
                    if (data.supplierId) {
                        document.getElementById('supplierId').value = data.supplierId;
                        document.getElementById('supplierName').value = data.name || '';
                        document.getElementById('supplierCertification').value = data.certification || '';
                        document.getElementById('supplierModal').classList.remove('hidden');
                    } else {
                        showNotification('Không tìm thấy nhà cung cấp', 'error');
                    }
                })
                .catch(error => {
                    console.error('Error:', error);
                    showNotification('Lỗi khi tải dữ liệu', 'error');
                });
        }

        // Close Modal
        function closeModal() {
            document.getElementById('supplierModal').classList.add('hidden');
            document.getElementById('supplierForm').reset();
            document.getElementById('nameError').classList.add('hidden');
        }

        // Handle Form Submit
        function handleSubmit(event) {
            event.preventDefault();
            
            const formData = new FormData(event.target);
            const name = formData.get('name').trim();
            const certification = formData.get('certification').trim();
            
            // Client-side validation
            if (!name) {
                showFieldError('nameError', 'Tên nhà cung cấp không được để trống');
                return;
            }
            
            if (name.length > 100) {
                showFieldError('nameError', 'Tên nhà cung cấp không được vượt quá 100 ký tự');
                return;
            }
            
            const action = currentEditId ? 'update' : 'create';
            if (currentEditId) {
                formData.set('id', currentEditId);
            }
            formData.set('action', action);
            
            // Submit to server
            fetch(contextPath + '/admin/supplier', {
                method: 'POST',
                body: formData
            })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    showNotification(data.message, 'success');
                    closeModal();
                    setTimeout(() => location.reload(), 1000);
                } else {
                    showNotification(data.message, 'error');
                }
            })
            .catch(error => {
                console.error('Error:', error);
                showNotification('Lỗi khi lưu dữ liệu', 'error');
            });
        }

        // Delete Supplier
        function deleteSupplier(id) {
            if (!confirm('Bạn có chắc chắn muốn xóa nhà cung cấp này?\n\nLưu ý: Không thể xóa nếu còn sản phẩm trong kho liên kết.')) {
                return;
            }
            
            const formData = new FormData();
            formData.set('action', 'delete');
            formData.set('id', id);
            
            fetch(contextPath + '/admin/supplier', {
                method: 'POST',
                body: formData
            })
            .then(response => response.json())
            .then(data => {
                if (data.success) {
                    showNotification(data.message, 'success');
                    setTimeout(() => location.reload(), 1000);
                } else {
                    showNotification(data.message, 'error');
                }
            })
            .catch(error => {
                console.error('Error:', error);
                showNotification('Lỗi khi xóa dữ liệu', 'error');
            });
        }

        // Search functionality
        document.getElementById('searchInput').addEventListener('input', function(e) {
            const searchTerm = e.target.value.toLowerCase();
            const rows = document.querySelectorAll('#supplierTableBody tr[data-supplier-id]');
            
            rows.forEach(row => {
                const name = row.querySelector('td:nth-child(2)').textContent.toLowerCase();
                const certification = row.querySelector('td:nth-child(3)').textContent.toLowerCase();
                
                if (name.includes(searchTerm) || certification.includes(searchTerm)) {
                    row.style.display = '';
                } else {
                    row.style.display = 'none';
                }
            });
        });

        // Show field error
        function showFieldError(fieldId, message) {
            const errorElement = document.getElementById(fieldId);
            errorElement.textContent = message;
            errorElement.classList.remove('hidden');
        }

        // Show notification
        function showNotification(message, type) {
            const bgColor = type === 'success' ? 'bg-green-500' : 'bg-red-500';
            const notification = document.createElement('div');
            notification.className = `fixed top-4 right-4 ${bgColor} text-white px-6 py-3 rounded-xl shadow-lg z-50 animate-fade-in`;
            notification.textContent = message;
            document.body.appendChild(notification);
            
            setTimeout(() => {
                notification.remove();
            }, 3000);
        }

        // Close modal on Escape key
        document.addEventListener('keydown', function(e) {
            if (e.key === 'Escape') {
                closeModal();
            }
        });
    </script>
</body>
</html>
