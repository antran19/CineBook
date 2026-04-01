// ===== CINEMA MAP - Leaflet.js =====
// Tính năng:
// - Bấm "Vị trí của tôi" → chỉ đánh dấu vị trí, zoom vào
// - Bấm vào rạp → hiện khoảng cách + đường đi cụ thể (nếu đã có vị trí)

document.addEventListener('DOMContentLoaded', function() {
    // 1. Load Leaflet CSS
    var css = document.createElement('link');
    css.rel = 'stylesheet';
    css.href = 'https://unpkg.com/leaflet@1.9.4/dist/leaflet.css';
    document.head.appendChild(css);

    // 2. Load Leaflet JS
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

function initCinemaMap() {
    var mapDiv = document.getElementById('cinemaMap');
    if (!mapDiv) return;
    mapDiv.innerHTML = '';

    // Bản đồ trung tâm TP.HCM
    var map = L.map('cinemaMap', {
        center: [10.78, 106.68], zoom: 13,
        minZoom: 6, maxZoom: 18,
        maxBounds: [[8, 102], [24, 110]],
        zoomControl: true
    });

    // Tile layer - Google Maps style (sáng, có nhãn tiếng Việt)
    L.tileLayer('https://{s}.basemaps.cartocdn.com/rastertiles/voyager/{z}/{x}/{y}{r}.png', {
        attribution: '© CARTO', subdomains: 'abcd'
    }).addTo(map);

    // Icon rạp chiếu
    var cinemaIcon = L.divIcon({
        className: '',
        html: '<div style="background:linear-gradient(135deg,#E50914,#ff4757);width:36px;height:36px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:#fff;font-size:1rem;box-shadow:0 4px 15px rgba(229,9,20,0.5);border:3px solid rgba(255,255,255,0.9);transition:transform 0.3s"><i class="bi bi-camera-reels"></i></div>',
        iconSize: [36, 36], iconAnchor: [18, 36], popupAnchor: [0, -36]
    });

    // Icon rạp đang chọn (lớn hơn)
    var cinemaActiveIcon = L.divIcon({
        className: '',
        html: '<div style="background:linear-gradient(135deg,#E50914,#ff4757);width:44px;height:44px;border-radius:50%;display:flex;align-items:center;justify-content:center;color:#fff;font-size:1.2rem;box-shadow:0 6px 25px rgba(229,9,20,0.7);border:3px solid #fff;animation:pulseMarker 1.5s infinite"><i class="bi bi-camera-reels"></i></div>',
        iconSize: [44, 44], iconAnchor: [22, 44], popupAnchor: [0, -44]
    });

    // Haversine - tính khoảng cách (km)
    function haversine(lat1, lon1, lat2, lon2) {
        var R = 6371;
        var dLat = (lat2 - lat1) * Math.PI / 180;
        var dLon = (lon2 - lon1) * Math.PI / 180;
        var a = Math.sin(dLat / 2) * Math.sin(dLat / 2) +
            Math.cos(lat1 * Math.PI / 180) * Math.cos(lat2 * Math.PI / 180) *
            Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
    }

    // Format khoảng cách
    function formatDist(km) {
        return km < 1 ? (Math.round(km * 1000) + ' m') : (km.toFixed(1) + ' km');
    }

    // State
    var userLat = null, userLng = null;
    var userMarker = null, routeLine = null;
    var selectedCinemaEl = null;

    // Thêm marker cho từng rạp
    document.querySelectorAll('.cinema-item').forEach(function(el) {
        var lat = parseFloat(el.dataset.lat), lng = parseFloat(el.dataset.lng);
        if (isNaN(lat) || isNaN(lng)) return;
        var name = el.dataset.name;
        var addrSpan = el.querySelector('.cinema-addr');
        var addr = addrSpan ? addrSpan.textContent.trim() : '';

        var marker = L.marker([lat, lng], { icon: cinemaIcon }).addTo(map)
            .bindPopup('<b style="color:#E50914">' + name + '</b><br><small>' + addr + '</small>');
        el._marker = marker;
        el._lat = lat;
        el._lng = lng;

        // ===== Click rạp =====
        el.onclick = function() {
            // Reset các rạp khác
            document.querySelectorAll('.cinema-item').forEach(function(i) {
                i.classList.remove('active');
                if (i._marker && i !== el) {
                    i._marker.setIcon(cinemaIcon);
                }
                // Ẩn badge + nút chỉ đường của rạp khác
                var otherBadge = i.querySelector('.dist-badge');
                if (otherBadge && i !== el) otherBadge.style.display = 'none';
                var otherBtn = i.querySelector('.btn-directions');
                if (otherBtn && i !== el) otherBtn.style.display = 'none';
            });

            el.classList.add('active');
            marker.setIcon(cinemaActiveIcon);

            // Xóa đường đi cũ
            if (routeLine) {
                if (routeLine._shadow) map.removeLayer(routeLine._shadow);
                map.removeLayer(routeLine);
                routeLine = null;
            }

            // Nếu CHƯA có vị trí user → chỉ zoom vào rạp
            if (userLat === null) {
                map.setView([lat, lng], 16, { animate: true });
                marker.openPopup();
                return;
            }

            // ===== Có vị trí user → hiện khoảng cách + đường đi =====
            var dist = haversine(userLat, userLng, lat, lng);

            // Hiện badge khoảng cách trên rạp được chọn
            var badge = el.querySelector('.dist-badge');
            var val = el.querySelector('.dist-val');
            if (badge && val) {
                badge.style.display = 'inline';
                val.textContent = formatDist(dist);
            }

            // Hiện nút "Chỉ đường" → mở Google Maps
            var dirBtn = el.querySelector('.btn-directions');
            if (dirBtn) {
                dirBtn.style.display = 'inline-flex';
                dirBtn.onclick = function(e) {
                    e.stopPropagation();
                    window.open('https://www.google.com/maps/dir/' + userLat + ',' + userLng + '/' + lat + ',' + lng, '_blank');
                };
            }

            // Popup chi tiết hơn
            marker.bindPopup(
                '<div style="min-width:180px">' +
                '<b style="color:#E50914;font-size:1rem">' + name + '</b><br>' +
                '<small style="color:#666">' + addr + '</small>' +
                '<hr style="margin:8px 0;border-color:#eee">' +
                '<div style="display:flex;align-items:center;gap:6px;color:#3B82F6;font-weight:600">' +
                '<i class="bi bi-signpost-2"></i> ' + formatDist(dist) + ' từ vị trí của bạn' +
                '</div>' +
                '</div>'
            ).openPopup();

            // Vẽ đường đi thực tế bằng OSRM
            fetchRoute(userLat, userLng, lat, lng, function(coords) {
                if (routeLine) map.removeLayer(routeLine);
                if (coords && coords.length > 0) {
                    routeLine = L.polyline(coords, {
                        color: '#3B82F6', weight: 4, opacity: 0.85,
                        smoothFactor: 1,
                        dashArray: null
                    }).addTo(map);
                    // Thêm viền shadow
                    var shadowLine = L.polyline(coords, {
                        color: '#1E3A5F', weight: 8, opacity: 0.3
                    }).addTo(map);
                    routeLine._shadow = shadowLine;
                } else {
                    // Fallback: đường thẳng nếu OSRM fail
                    routeLine = L.polyline([[userLat, userLng], [lat, lng]], {
                        color: '#3B82F6', weight: 3, dashArray: '8,6', opacity: 0.7
                    }).addTo(map);
                }
                // Zoom fit cả 2 điểm
                map.fitBounds([[userLat, userLng], [lat, lng]], {
                    padding: [70, 70], maxZoom: 16, animate: true
                });
            });
        };

        // Click marker trên bản đồ → trigger click rạp
        marker.on('click', function() {
            el.click();
            // Scroll rạp vào view
            el.scrollIntoView({ behavior: 'smooth', block: 'center' });
        });
    });

    // ===== Lấy đường đi thực tế từ OSRM =====
    function fetchRoute(lat1, lng1, lat2, lng2, callback) {
        var url = 'https://router.project-osrm.org/route/v1/driving/' +
            lng1 + ',' + lat1 + ';' + lng2 + ',' + lat2 +
            '?overview=full&geometries=geojson';

        fetch(url)
            .then(function(r) { return r.json(); })
            .then(function(data) {
                if (data.routes && data.routes.length > 0) {
                    var coords = data.routes[0].geometry.coordinates.map(function(c) {
                        return [c[1], c[0]]; // GeoJSON [lng,lat] → Leaflet [lat,lng]
                    });
                    callback(coords);
                } else {
                    callback(null);
                }
            })
            .catch(function() { callback(null); });
    }

    // ===== Nút "Vị trí của tôi" - CHỈ đánh dấu vị trí, KHÔNG hiện khoảng cách =====
    var btnLocate = document.getElementById('btnLocate');
    btnLocate.onclick = function() {
        if (!navigator.geolocation) {
            alert('Trình duyệt không hỗ trợ GPS');
            return;
        }

        // Hiện trạng thái đang tìm
        btnLocate.innerHTML = '<i class="bi bi-arrow-repeat spin-icon"></i> Đang tìm...';
        btnLocate.disabled = true;

        navigator.geolocation.getCurrentPosition(function(pos) {
            userLat = pos.coords.latitude;
            userLng = pos.coords.longitude;

            // Xóa marker cũ + route cũ
            if (userMarker) map.removeLayer(userMarker);
            if (routeLine) {
                if (routeLine._shadow) map.removeLayer(routeLine._shadow);
                map.removeLayer(routeLine);
                routeLine = null;
            }

            // Marker vị trí user - Chấm xanh pulsing
            userMarker = L.marker([userLat, userLng], {
                icon: L.divIcon({
                    className: '',
                    html: '<div style="position:relative">' +
                          '<div style="width:18px;height:18px;background:#3B82F6;border:3px solid #fff;border-radius:50%;box-shadow:0 0 15px rgba(59,130,246,0.6);position:relative;z-index:2"></div>' +
                          '<div style="position:absolute;top:50%;left:50%;transform:translate(-50%,-50%);width:40px;height:40px;background:rgba(59,130,246,0.15);border-radius:50%;animation:pulseUser 2s infinite;z-index:1"></div>' +
                          '</div>',
                    iconSize: [40, 40], iconAnchor: [20, 20]
                }),
                zIndexOffset: 1000
            }).addTo(map).bindPopup(
                '<div style="text-align:center">' +
                '<b style="color:#3B82F6"><i class="bi bi-geo-alt-fill"></i> Vị trí của bạn</b>' +
                '<br><small style="color:#888">Bấm vào rạp để xem khoảng cách</small>' +
                '</div>'
            ).openPopup();

            // Zoom vào vị trí user
            map.setView([userLat, userLng], 15, { animate: true });

            // Reset nút
            btnLocate.innerHTML = '<i class="bi bi-check-circle-fill"></i> Đã xác định vị trí';
            btnLocate.classList.remove('btn-outline-light');
            btnLocate.classList.add('btn-primary');
            btnLocate.disabled = false;

            // Sắp xếp rạp theo khoảng cách (nhưng KHÔNG hiện badge)
            var items = document.querySelectorAll('.cinema-item');
            items.forEach(function(el) {
                var lat = parseFloat(el.dataset.lat), lng = parseFloat(el.dataset.lng);
                if (!isNaN(lat) && !isNaN(lng)) {
                    el._dist = haversine(userLat, userLng, lat, lng);
                }
            });
            var list = document.getElementById('cinemaList');
            Array.from(items).sort(function(a, b) {
                return (a._dist || 999999) - (b._dist || 999999);
            }).forEach(function(el) { list.appendChild(el); });

        }, function(err) {
            alert('Không thể lấy vị trí. Vui lòng cho phép truy cập GPS.');
            btnLocate.innerHTML = '<i class="bi bi-crosshair"></i> Vị trí của tôi';
            btnLocate.disabled = false;
        }, {
            enableHighAccuracy: true,
            timeout: 10000,
            maximumAge: 60000
        });
    };

    // CSS animations
    var style = document.createElement('style');
    style.textContent =
        '@keyframes pulseUser { 0% { transform: translate(-50%,-50%) scale(1); opacity: 0.6; } ' +
        '100% { transform: translate(-50%,-50%) scale(2.5); opacity: 0; } }' +
        '@keyframes pulseMarker { 0%, 100% { box-shadow: 0 6px 25px rgba(229,9,20,0.7); } ' +
        '50% { box-shadow: 0 6px 35px rgba(229,9,20,0.9), 0 0 0 8px rgba(229,9,20,0.15); } }' +
        '.spin-icon { animation: spin360 1s linear infinite; }' +
        '@keyframes spin360 { to { transform: rotate(360deg); } }';
    document.head.appendChild(style);
}
