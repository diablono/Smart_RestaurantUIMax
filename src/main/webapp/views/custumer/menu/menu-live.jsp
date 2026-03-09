<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="vi">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Thực đơn - Maison D'Or</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/maison-dor.css">
    <link href="https://fonts.googleapis.com/css2?family=Playfair+Display:wght@400;600;700&display=swap" rel="stylesheet">
    <style>
        .menu-grid {
            display: grid;
            grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
            gap: 20px;
        }
        .menu-item-card {
            display: flex;
            gap: 16px;
            padding: 16px;
        }
        .menu-item-img {
            width: 110px;
            height: 110px;
            border-radius: var(--md-radius);
            object-fit: cover;
            flex-shrink: 0;
        }
        .realtime-badge {
            display: inline-flex;
            align-items: center;
            gap: 6px;
            padding: 6px 10px;
            border-radius: 999px;
            background: rgba(40, 209, 124, 0.12);
            border: 1px solid rgba(40, 209, 124, 0.35);
            color: #28d17c;
            font-size: 0.75rem;
            margin-top: 8px;
        }
    </style>
</head>
<body>
    <jsp:include page="/views/includes/header.jsp"/>

    <main class="md-container" style="padding: 56px 20px 80px;">
        <div style="text-align: center; margin-bottom: 42px;">
            <span style="color: var(--md-primary); font-size: 0.85rem; font-weight: 700; letter-spacing: 0.18em; text-transform: uppercase;">Thực Đơn</span>
            <h1 style="font-family: var(--md-font-serif); font-size: 2.5rem; color: var(--md-text); margin: 10px 0 12px;">Món ăn đang phục vụ</h1>
            <p style="color: var(--md-text-muted);">Dữ liệu đồng bộ realtime từ hệ thống admin</p>
            <div class="realtime-badge" id="menuRealtimeBadge">● Đang kết nối realtime</div>
        </div>

        <div class="menu-grid">
            <c:choose>
                <c:when test="${not empty menuItems}">
                    <c:forEach var="item" items="${menuItems}">
                        <div class="md-card menu-item-card">
                            <img class="menu-item-img" src="${pageContext.request.contextPath}/menu-image/${item.menuItemId}?v=${item.menuItemId}" alt="${item.name}" onerror="this.src='${pageContext.request.contextPath}/assets/images/pizza.jpg'">
                            <div style="display:flex; flex-direction:column; justify-content:space-between; flex:1;">
                                <div>
                                    <h3 style="font-family:var(--md-font-serif); color:var(--md-text); margin:0 0 6px; font-size:1.2rem;">${item.name}</h3>
                                    <p style="color:var(--md-text-muted); font-size:0.85rem;">Mã món: #${item.menuItemId}</p>
                                </div>
                                <div style="display:flex; justify-content:space-between; align-items:center; margin-top:12px;">
                                    <span style="color:var(--md-primary); font-weight:700; font-size:1.1rem;">${item.price}₫</span>
                                    <a href="${pageContext.request.contextPath}/booking" class="md-btn md-btn-secondary" style="padding:8px 14px; font-size:0.82rem;">Đặt bàn</a>
                                </div>
                            </div>
                        </div>
                    </c:forEach>
                </c:when>
                <c:otherwise>
                    <div class="md-card" style="padding:28px; text-align:center; color:var(--md-text-muted); grid-column:1/-1;">Hiện chưa có món ăn nào.</div>
                </c:otherwise>
            </c:choose>
        </div>
    </main>

    <script>
        (function () {
            const contextPath = '${pageContext.request.contextPath}';
            const badge = document.getElementById('menuRealtimeBadge');
            const source = new EventSource(contextPath + '/events/menu');

            source.addEventListener('connected', function () {
                badge.textContent = '● Đang kết nối realtime';
            });

            source.addEventListener('changed', function () {
                window.location.reload();
            });

            source.onerror = function () {
                badge.textContent = '● Mất kết nối, đang thử lại...';
            };
        })();
    </script>
</body>
</html>
