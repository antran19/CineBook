/**
 * CineBook - Main JavaScript
 * 
 * File JS chính chứa các chức năng chung:
 * - Hiệu ứng navbar khi cuộn trang
 * - Thông báo đẹp bằng SweetAlert2
 */

// ===== NAVBAR: Đổi màu khi cuộn trang =====
// Khi cuộn xuống > 50px, navbar sẽ thêm background đậm hơn
window.addEventListener('scroll', function() {
    const navbar = document.querySelector('.navbar');
    if (navbar) {
        if (window.scrollY > 50) {
            navbar.style.background = 'rgba(10, 10, 10, 0.98)';
            navbar.style.boxShadow = '0 2px 20px rgba(0, 0, 0, 0.5)';
        } else {
            navbar.style.background = 'rgba(10, 10, 10, 0.95)';
            navbar.style.boxShadow = 'none';
        }
    }
});

// ===== SMOOTH SCROLL (Cuộn mượt) =====
document.querySelectorAll('a[href^="#"]').forEach(anchor => {
    anchor.addEventListener('click', function(e) {
        e.preventDefault();
        const target = document.querySelector(this.getAttribute('href'));
        if (target) {
            target.scrollIntoView({ behavior: 'smooth', block: 'start' });
        }
    });
});

/**
 * Hiển thị thông báo đẹp bằng SweetAlert2
 * 
 * Cách dùng:
 *   showNotification('success', 'Đặt vé thành công!');
 *   showNotification('error', 'Có lỗi xảy ra!');
 * 
 * @param {string} type - Loại thông báo: 'success', 'error', 'warning', 'info'
 * @param {string} message - Nội dung thông báo
 */
function showNotification(type, message) {
    const Toast = Swal.mixin({
        toast: true,           // Hiển thị dạng nhỏ
        position: 'top-end',   // Góc trên phải
        showConfirmButton: false,
        timer: 3000,           // Tự đóng sau 3 giây
        timerProgressBar: true,
        background: '#1A1A2E',
        color: '#FFFFFF',
        didOpen: (toast) => {
            toast.addEventListener('mouseenter', Swal.stopTimer);
            toast.addEventListener('mouseleave', Swal.resumeTimer);
        }
    });

    Toast.fire({ icon: type, title: message });
}

/**
 * Format số tiền VND
 * VD: formatVND(75000) => "75.000₫"
 */
function formatVND(amount) {
    return new Intl.NumberFormat('vi-VN').format(amount) + '₫';
}

// ===== LOG KHI TRANG TẢI XONG =====
console.log('🎬 CineBook loaded successfully!');
