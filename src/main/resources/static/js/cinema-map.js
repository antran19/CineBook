// ===== CINEMA MAP - Leaflet.js =====
// File này được load sau khi trang hiển thị xong

document.addEventListener('DOMContentLoaded', function() {
    // 1. Load Leaflet CSS
    var css = document.createElement('link');
    css.rel = 'stylesheet';
    css.href = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css';
    document.head.appendChild(css);

    // 2. Load Leaflet JS (async) -> khởi tạo bản đồ sau khi load
    var js = document.createElement('script');
    js.src = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.js';
    js.onload = function() { initCinemaMap(); };
    js.onerror = function() {
        document.getElementById('cinemaMap').innerHTML =
            '<div style="text-align:center;color:#888;padding:40px;">' +
            '<i class="bi bi-wifi-off" style="font-size:3rem;"></i>' +
            '<p>Không thể tải bản đồ.<br>Vui lòng kiểm tra kết nối mạng.</p></div>';
    };
    document.body.appendChild(js);
});

// Khởi tạo bản đồ Leaflet
function initCinemaMap() {
    var mapDiv = document.getElementById('cinemaMap');
    if (!mapDiv) return;
    mapDiv.innerHTML = '';

    // Bản đồ trung tâm TP.HCM, giới hạn trong VN
    var map = L.map('cinemaMap', {
        center: [10.78, 106.68], zoom: 12,
        minZoom: 6, maxZoom: 18,
        maxBounds: [[8, 102], [24, 110]]
    });

    // Tile CartoDB Voyager (tiếng Việt)
    L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
        attribution: 'CARTO', subdomains: 'abcd'
    }).addTo(map);

    // Icon đỏ cho rạp
    var icon = L.divIcon({
        className: '',
        html: '<div style="background:linear-gradient(135deg,#E50914,#ff4757);width:34px;height:34px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:#fff;font-size:0.9rem;box-shadow:0 4px 15px rgba(229,9,20,0.5);border:3px solid #fff"><i class="bi bi-camera-reels"></i></div>',
        iconSize: [34, 34], iconAnchor: [17, 34], popupAnchor: [0, -34]
    });

    // Thêm marker cho từng rạp
    document.querySelectorAll('.cinema-item').forEach(function(el) {
        var lat = parseFloat(el.dataset.lat), lng = parseFloat(el.dataset.lng);
        if (isNaN(lat) || isNaN(lng)) return;
        var name = el.dataset.name;
        var addrSpan = el.querySelector('.cinema-addr');
        var addr = addrSpan ? addrSpan.textContent.trim() : '';
        var m = L.marker([lat, lng], { icon: icon }).addTo(map)
            .bindPopup('<b style="color:#E50914">' + name + '</b><br><small>' + addr + '</small>');
        el._marker = m;

        // Click rạp -> zoom vào trên bản đồ
        el.onclick = function() {
            document.querySelectorAll('.cinema-item').forEach(function(i) { i.classList.remove('active'); });
            el.classList.add('active');
            map.setView([lat, lng], 15, { animate: true });
            m.openPopup();
        };
    });

    // Công thức Haversine - tính khoảng cách (km) giữa 2 tọa độ GPS
    function haversine(lat1, lon1, lat2, lon2) {
        var R = 6371;
        var dLat = (lat2 - lat1) * Math.PI / 180;
        var dLon = (lon2 - lon1) * Math.PI / 180;
        var a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    var userMarker = null, routeLine = null;

    // Nút "Vị trí của tôi"
    document.getElementById('btnLocate').onclick = function() {
        if (!navigator.geolocation) { alert('Trình duyệt không hỗ trợ GPS'); return; }

        navigator.geolocation.getCurrentPosition(function(pos) {
            var uLat = pos.coords.latitude, uLng = pos.coords.longitude;
            if (userMarker) map.removeLayer(userMarker);
            if (routeLine) map.removeLayer(routeLine);

            // Marker vị trí user (chấm xanh)
            userMarker = L.marker([uLat, uLng], {
                icon: L.divIcon({
                    className: '',
                    html: '<div style="width:20px;height:20px;background:#3B82F6;border:3px solid #fff;border-radius:50%;box-shadow:0 0 20px rgba(59,130,246,0.7)"></div>',
                    iconSize: [20, 20], iconAnchor: [10, 10]
                })
            }).addTo(map).bindPopup('<b>Bạn đang ở đây</b>').openPopup();

            // Tính khoảng cách + hiện badge
            var nearest = null, nearestDist = 999999;
            var items = document.querySelectorAll('.cinema-item');
            items.forEach(function(el) {
                var lat = parseFloat(el.dataset.lat), lng = parseFloat(el.dataset.lng);
                if (isNaN(lat) || isNaN(lng)) return;
                var dist = haversine(uLat, uLng, lat, lng);
                var badge = el.querySelector('.dist-badge');
                var val = el.querySelector('.dist-val');
                if (badge && val) {
                    badge.style.display = 'inline';
                    val.textContent = dist < 1 ? (Math.round(dist * 1000) + ' m') : (dist.toFixed(1) + ' km');
                }
                el._dist = dist;
                if (dist < nearestDist) { nearestDist = dist; nearest = el; }
            });

            // Sắp xếp rạp gần nhất lên đầu
            var list = document.getElementById('cinemaList');
            Array.from(items).sort(function(a, b) {
                return (a._dist || 999999) - (b._dist || 999999);
            }).forEach(function(el) { list.appendChild(el); });

            // Vẽ đường nối đến rạp gần nhất
            if (nearest) {
                nearest.classList.add('active');
                var nLat = parseFloat(nearest.dataset.lat), nLng = parseFloat(nearest.dataset.lng);
                routeLine = L.polyline([[uLat, uLng], [nLat, nLng]], {
                    color: '#E50914', weight: 3, dashArray: '10,6', opacity: 0.8
                }).addTo(map);
                map.fitBounds([[uLat, uLng], [nLat, nLng]], { padding: [60, 60] });
                if (nearest._marker) nearest._marker.openPopup();
            } else {
                map.setView([uLat, uLng], 14);
            }
        }, function() {
            alert('Không thể lấy vị trí. Vui lòng cho phép truy cập GPS.');
        });
    };
}
