/* =========================================================
   CampusBook — Web UI
   Modul Autentikasi & Pengguna (Zahid Abdullah Nur Mukhlihsin)

   - Login lewat PHP REST API (api/auth/login.php), dengan
     cadangan akun demo bila halaman dibuka tanpa server.
   - Tampilan & menu mengikuti peran (STUDENT / ADMIN).
   - Data peminjaman demo disimpan di localStorage browser.
   ========================================================= */
(function () {
    'use strict';

    // ---------------------------------------------------------
    // Konstanta
    // ---------------------------------------------------------
    const STORE_KEY = 'campusbook.demo.v6';
    const SESSION_KEY = 'campusbook.session';
    const REMEMBER_KEY = 'campusbook.rememberEmail';

    const OPEN_HOUR = 6;
    const CLOSE_HOUR = 22;
    const SPAN = CLOSE_HOUR - OPEN_HOUR;
    const MAX_HOURS = 4;

    const DEMO_USERS = [
        { id: 1, name: 'Zahid Abdullah Nur Mukhlihsin', email: 'zahid@campusbook.ac.id', password: 'student123', role: 'STUDENT', nim: '230101001', nip: '' },
        { id: 5, name: 'Dr. Adi Budi Kusuma (ABK)', email: 'dosen@campusbook.ac.id', password: 'dosen123', role: 'LECTURER', nim: '', nip: '198204152008011002' },
        { id: 2, name: 'Admin Kampus', email: 'admin@campusbook.ac.id', password: 'admin123', role: 'ADMIN', nim: '', nip: '198501012010011001' }
    ];

    const VIEWS = {
        STUDENT: [
            { id: 'jadwal', label: 'Jadwal' },
            { id: 'pengajuan', label: 'Pengajuan saya' },
            { id: 'akun', label: 'Akun', hidden: true }
        ],
        LECTURER: [
            { id: 'jadwal', label: 'Jadwal' },
            { id: 'pengajuan', label: 'Pengajuan saya' },
            { id: 'akun', label: 'Akun', hidden: true }
        ],
        ADMIN: [
            { id: 'antrean', label: 'Antrean' },
            { id: 'jadwal', label: 'Jadwal' },
            { id: 'fasilitas', label: 'Fasilitas' },
            { id: 'akun', label: 'Akun', hidden: true }
        ]
    };
    const ALL_VIEWS = ['jadwal', 'pengajuan', 'antrean', 'fasilitas', 'akun'];

    const STATUS_LABEL = { PENDING: 'Menunggu', APPROVED: 'Disetujui', REJECTED: 'Ditolak', CANCELLED: 'Dibatalkan' };
    const FACILITY_TYPES = ['Laboratorium', 'Aula', 'Ruang Rapat', 'Co-Working Space', 'Studio', 'Area Terbuka', 'Ruang Kelas'];
    const REJECT_PRESETS = [
        'Jadwal bentrok dengan kegiatan lain',
        'Jumlah peserta melebihi kapasitas ruang',
        'Ruang sedang dalam perawatan',
        'Keperluan kurang jelas'
    ];

    const DAY_SHORT = ['Min', 'Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab'];
    const DAY_LONG = ['Minggu', 'Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu'];
    const MON_SHORT = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];
    const MON_LONG = ['Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni', 'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'];

    const svg = (d, size = 16) => `<svg width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true">${d}</svg>`;
    const ICON = {
        left: svg('<path d="m15 18-6-6 6-6"/>'),
        right: svg('<path d="m9 18 6-6-6-6"/>'),
        close: svg('<path d="M18 6 6 18M6 6l12 12"/>', 18),
        down: svg('<path d="m6 9 6 6 6-6"/>', 14),
        grid: svg('<rect x="3" y="3" width="7" height="7" rx="1"/><rect x="14" y="3" width="7" height="7" rx="1"/><rect x="3" y="14" width="7" height="7" rx="1"/><rect x="14" y="14" width="7" height="7" rx="1"/>', 15),
        timeline: svg('<path d="M3 6h18M3 12h12M3 18h16"/>', 15),
        calendar: svg('<rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/>', 16),
        inbox: svg('<polyline points="22 12 16 12 14 15 10 15 8 12 2 12"/><path d="M5.45 5.11 2 12v6a2 2 0 0 0 2 2h16a2 2 0 0 0 2-2v-6l-3.45-6.89A2 2 0 0 0 16.76 4H7.24a2 2 0 0 0-1.79 1.11z"/>', 16),
        building: svg('<rect x="4" y="2" width="16" height="20" rx="2"/><path d="M9 22v-4h6v4M8 6h.01M16 6h.01M12 6h.01M12 10h.01M12 14h.01M16 10h.01M16 14h.01M8 10h.01M8 14h.01"/>', 16),
        list: svg('<path d="M8 6h13M8 12h13M8 18h13M3 6h.01M3 12h.01M3 18h.01"/>', 16),
        menu: svg('<path d="M3 12h18M3 6h18M3 18h18"/>', 18)
    };
    const MARK = `<svg width="18" height="18" viewBox="0 0 24 24" aria-hidden="true"><rect x="2.5" y="4" width="19" height="17" rx="3" fill="none" stroke="currentColor" stroke-width="2"/><path d="M2.5 9h19M8 2.5v3M16 2.5v3" stroke="currentColor" stroke-width="2" stroke-linecap="round"/><rect x="6" y="12" width="7" height="5" rx="1" fill="currentColor"/></svg>`;
    const BRAND_LOCKUP = `<span class="brand-mark">${MARK}</span><span class="brand-meta"><strong>CampusBook</strong><span>Tel-U Surabaya</span></span>`;

    // ---------------------------------------------------------
    // Utilitas
    // ---------------------------------------------------------
    const $ = (sel, root = document) => root.querySelector(sel);
    const $$ = (sel, root = document) => Array.from(root.querySelectorAll(sel));

    function esc(value) {
        return String(value ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
    }

    const pad = (n) => String(n).padStart(2, '0');
    const isoDate = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
    const parseDate = (s) => { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); };
    const addDays = (d, n) => { const x = new Date(d.getFullYear(), d.getMonth(), d.getDate()); x.setDate(x.getDate() + n); return x; };
    const todayISO = () => isoDate(new Date());
    const hourLabel = (h) => {
        const whole = Math.floor(h);
        const mins = Math.round((h - whole) * 60);
        return `${pad(whole)}.${pad(mins)}`;
    };
    const formatDur = (h) => Number.isInteger(h) ? `${h} jam` : `${String(h).replace('.', ',')} jam`;
    const timeRange = (b) => `${hourLabel(b.start)}–${hourLabel(b.end)}`;

    function dateLong(s) {
        const d = parseDate(s);
        return `${DAY_LONG[d.getDay()]}, ${d.getDate()} ${MON_LONG[d.getMonth()]} ${d.getFullYear()}`;
    }

    function dateShort(s) {
        const d = parseDate(s);
        return `${DAY_SHORT[d.getDay()]}, ${d.getDate()} ${MON_SHORT[d.getMonth()]}`;
    }

    function dateFriendly(s) {
        const t = todayISO();
        if (s === t) return 'Hari ini';
        if (s === isoDate(addDays(new Date(), 1))) return 'Besok';
        return dateShort(s);
    }

    function stamp(ts) {
        const d = new Date(ts);
        return `${d.getDate()} ${MON_SHORT[d.getMonth()]} ${d.getFullYear()}, ${pad(d.getHours())}.${pad(d.getMinutes())}`;
    }

    function relTime(ts) {
        const m = Math.round((Date.now() - ts) / 60000);
        if (m < 1) return 'baru saja';
        if (m < 60) return `${m} menit lalu`;
        const h = Math.round(m / 60);
        if (h < 24) return `${h} jam lalu`;
        return `${Math.round(h / 24)} hari lalu`;
    }

    const initials = (name) => name.split(/\s+/).filter(Boolean).slice(0, 2).map((w) => w[0]).join('').toUpperCase();
    const firstName = (name) => name.split(/\s+/)[0];

    function storageGet(store, key) { try { return store.getItem(key); } catch { return null; } }
    function storageSet(store, key, val) { try { store.setItem(key, val); } catch { /* abaikan */ } }
    function storageRemove(store, key) { try { store.removeItem(key); } catch { /* abaikan */ } }

    // ---------------------------------------------------------
    // Data demo
    // ---------------------------------------------------------
    function seedData() {
        const now = Date.now();
        const ago = (h) => now - h * 3600e3;
        const day = (n) => isoDate(addDays(new Date(), n));

        const people = {
            zahid: { email: 'zahid@campusbook.ac.id', name: 'Zahid Abdullah Nur Mukhlihsin' },
            nadia: { email: 'nadia.putri@campusbook.ac.id', name: 'Nadia Putri Rahma' },
            raka: { email: 'raka.pratama@campusbook.ac.id', name: 'Raka Pratama' },
            salsa: { email: 'salsabila.huda@campusbook.ac.id', name: 'Salsabila Huda' }
        };

        function logFor(created, status) {
            const log = [{ at: created, text: 'Pengajuan dibuat' }];
            if (status === 'APPROVED') log.push({ at: created + 3 * 3600e3, text: 'Disetujui oleh Admin Kampus' });
            if (status === 'REJECTED') log.push({ at: created + 5 * 3600e3, text: 'Ditolak oleh Admin Kampus' });
            if (status === 'CANCELLED') log.push({ at: created + 20 * 3600e3, text: 'Dibatalkan oleh pemohon' });
            return log;
        }

        const mk = (id, facilityId, dayOffset, start, end, status, who, purpose, count, hoursAgo, reason = '') => {
            const createdAt = ago(hoursAgo);
            return {
                id, facilityId, date: day(dayOffset), start, end, status,
                email: who.email, name: who.name, purpose, people: count,
                createdAt, reason, log: logFor(createdAt, status)
            };
        };

        return {
            facilities: [
                // Aula, Co-Working, Studio & Area Terbuka (Gedung A Utama)
                { id: 1, name: 'Aula (G.21)', code: 'G.21', building: 'Gedung A Lantai Dasar', type: 'Aula', capacity: 250, active: true, note: '' },
                { id: 13, name: 'Co-Working Space (EduCafe)', code: '3.14', building: 'Gedung A Lt. 3', type: 'Co-Working Space', capacity: 45, active: true, note: '' },
                { id: 20, name: 'Studio (4.01)', code: '4.01', building: 'Gedung A Lt. 4', type: 'Studio', capacity: 25, active: true, note: '' },
                { id: 8, name: 'Ruang Rapat Lt. 2 (2.30A)', code: '2.30A', building: 'Gedung A Lt. 2', type: 'Ruang Rapat', capacity: 20, active: true, note: '' },
                { id: 9, name: 'Ruang Rapat Lt. 3 (3.09)', code: '3.09', building: 'Gedung A Lt. 3', type: 'Ruang Rapat', capacity: 24, active: true, note: '' },
                { id: 10, name: 'Ruang Rapat Mini 3S (3.16)', code: '3.16', building: 'Gedung A Lt. 3', type: 'Ruang Rapat', capacity: 12, active: true, note: '' },
                { id: 15, name: 'Ruang Rapat RG (3.04)', code: '3.04', building: 'Gedung A Lt. 3', type: 'Ruang Rapat', capacity: 15, active: true, note: '' },
                { id: 40, name: 'Ruang Rapat Excellence', code: 'EXC-3', building: 'Gedung A Lt. 3', type: 'Ruang Rapat', capacity: 30, active: true, note: '' },
                { id: 16, name: 'Lapangan Hybrid', code: 'LAP-HYB', building: 'Lantai Dasar', type: 'Area Terbuka', capacity: 100, active: true, note: '' },
                { id: 17, name: 'Lapangan Utama', code: 'LAP-UTM', building: 'Lantai Dasar', type: 'Area Terbuka', capacity: 300, active: true, note: '' },
                { id: 19, name: 'Area Gazebo Taman', code: 'GAZEBO', building: 'Lantai Dasar', type: 'Area Terbuka', capacity: 40, active: true, note: '' },

                // Laboratorium & Ruang Penunjang (Gedung C SBS Lt. 1–5, Gedung A & B)
                { id: 101, name: 'Lab LSCE (2.14)', code: '2.14', building: 'Gedung A Lt. 2', type: 'Laboratorium', capacity: 30, active: true, note: '' },
                { id: 102, name: 'Lab Fisika', code: 'B-FIS', building: 'Gedung B', type: 'Laboratorium', capacity: 35, active: true, note: '' },
                { id: 103, name: 'Ruang Inkubasi', code: 'B-INK', building: 'Gedung B', type: 'Co-Working Space', capacity: 25, active: true, note: '' },
                { id: 104, name: 'PORSCE Lab', code: 'C-LAB-101', building: 'Gedung C SBS Lt. 1', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 105, name: 'ID Lab', code: 'C-LAB-102', building: 'Gedung C SBS Lt. 1', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 106, name: 'Ruang Diskusi Lab Lt. 1', code: 'C-LAB-102A', building: 'Gedung C SBS Lt. 1', type: 'Ruang Rapat', capacity: 12, active: true, note: '' },
                { id: 107, name: 'Ruang Sidang Lab Lt. 1', code: 'C-LAB-103', building: 'Gedung C SBS Lt. 1', type: 'Ruang Rapat', capacity: 16, active: true, note: '' },
                { id: 108, name: 'BOX Lab', code: 'C-LAB-104', building: 'Gedung C SBS Lt. 1', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 109, name: 'Language Lab', code: 'C-LAB-106', building: 'Gedung C SBS Lt. 1', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 110, name: 'CERGEST Lab', code: 'C-LAB-107', building: 'Gedung C SBS Lt. 1', type: 'Laboratorium', capacity: 32, active: true, note: '' },
                { id: 111, name: 'Student Lounge 1', code: 'C-STL-01', building: 'Gedung C SBS Lt. 2', type: 'Co-Working Space', capacity: 30, active: true, note: '' },
                { id: 112, name: 'Student Lounge 2', code: 'C-STL-02', building: 'Gedung C SBS Lt. 2', type: 'Co-Working Space', capacity: 30, active: true, note: '' },
                { id: 113, name: 'COS(PI) Lab', code: 'C-LAB-201', building: 'Gedung C SBS Lt. 2', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 114, name: 'BEE Lab', code: 'C-LAB-203', building: 'Gedung C SBS Lt. 2', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 115, name: 'MOSHEL Lab', code: 'C-LAB-204', building: 'Gedung C SBS Lt. 2', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 116, name: 'TCON Lab', code: 'C-LAB-205', building: 'Gedung C SBS Lt. 2', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 117, name: 'ENI Lab', code: 'C-LAB-301', building: 'Gedung C SBS Lt. 3', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 118, name: 'BEST Lab', code: 'C-LAB-303', building: 'Gedung C SBS Lt. 3', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 119, name: 'SE Lab', code: 'C-LAB-304', building: 'Gedung C SBS Lt. 3', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 120, name: 'INTEREST Lab', code: 'C-LAB-305', building: 'Gedung C SBS Lt. 3', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 121, name: 'SCOUT Lab', code: 'C-LAB-306', building: 'Gedung C SBS Lt. 3', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 122, name: 'APDEV Lab', code: 'C-LAB-401', building: 'Gedung C SBS Lt. 4', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 123, name: 'CYCLD Lab', code: 'C-LAB-403', building: 'Gedung C SBS Lt. 4', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 124, name: 'SWENG Lab', code: 'C-LAB-404', building: 'Gedung C SBS Lt. 4', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 125, name: 'C-PROG Lab', code: 'C-LAB-405', building: 'Gedung C SBS Lt. 4', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 126, name: 'Digital Lab', code: 'C-LAB-501', building: 'Gedung C SBS Lt. 5', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 127, name: 'DATAI Lab', code: 'C-LAB-503', building: 'Gedung C SBS Lt. 5', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 128, name: 'QBI Lab', code: 'C-LAB-504', building: 'Gedung C SBS Lt. 5', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 129, name: 'GIM Lab', code: 'C-LAB-505', building: 'Gedung C SBS Lt. 5', type: 'Laboratorium', capacity: 36, active: false, note: 'Pembaruan workstation & perangkat' },
                { id: 130, name: 'CAM Lab', code: 'C-LAB-CAM', building: 'Gedung C SBS Lt. 2', type: 'Laboratorium', capacity: 36, active: true, note: '' },
                { id: 131, name: 'MANSYS Lab', code: 'C-LAB-MANSYS', building: 'Gedung C SBS Lt. 3', type: 'Laboratorium', capacity: 36, active: true, note: '' },

                // Ruang Kelas Gedung B
                { id: 201, name: 'Ruang Kelas B-CLS-101', code: 'B-CLS-101', building: 'Gedung B', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 202, name: 'Ruang Kelas B-CLS-102', code: 'B-CLS-102', building: 'Gedung B', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 203, name: 'Ruang Kelas B-CLS-104', code: 'B-CLS-104', building: 'Gedung B', type: 'Ruang Kelas', capacity: 60, active: true, note: '' },
                { id: 204, name: 'Ruang Kelas B-CLS-105', code: 'B-CLS-105', building: 'Gedung B', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 205, name: 'Ruang Kelas B-CLS-106', code: 'B-CLS-106', building: 'Gedung B', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },

                // Ruang Kelas Gedung A Utama Lt. 1
                { id: 301, name: 'Ruang Kelas (1.02)', code: '1.02', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 302, name: 'Ruang Kelas (1.03)', code: '1.03', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 303, name: 'Ruang Kelas (1.04)', code: '1.04', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 304, name: 'Ruang Kelas (1.05)', code: '1.05', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 305, name: 'Ruang Kelas (1.06)', code: '1.06', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 306, name: 'Ruang Kelas (1.07)', code: '1.07', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 307, name: 'Ruang Kelas (1.08)', code: '1.08', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 308, name: 'Ruang Kelas (1.09)', code: '1.09', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 309, name: 'Ruang Kelas (1.16)', code: '1.16', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 310, name: 'Ruang Kelas (1.17)', code: '1.17', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 311, name: 'Ruang Kelas (1.18)', code: '1.18', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 312, name: 'Ruang Kelas (1.19)', code: '1.19', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 313, name: 'Ruang Kelas (1.20)', code: '1.20', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 314, name: 'Ruang Kelas (1.21)', code: '1.21', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 315, name: 'Ruang Kelas (1.22)', code: '1.22', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 316, name: 'Ruang Kelas (1.27 B)', code: '1.27B', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 317, name: 'Ruang Kelas (A-1.06)', code: 'A-1.06', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 318, name: 'Ruang Kelas (A-1.07)', code: 'A-1.07', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 319, name: 'Ruang Kelas (B-1.05)', code: 'B-1.05', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 320, name: 'Ruang Kelas (B-1.06)', code: 'B-1.06', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 321, name: 'Ruang Kelas (B-1.07)', code: 'B-1.07', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 322, name: 'Ruang Kelas (B-1.08)', code: 'B-1.08', building: 'Gedung A Lt. 1', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },

                // Ruang Kelas Gedung A Utama Lt. 2
                { id: 26, name: 'Ruang Kelas (2.02)', code: '2.02', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 27, name: 'Ruang Kelas (2.03)', code: '2.03', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 28, name: 'Ruang Kelas (2.04)', code: '2.04', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 29, name: 'Ruang Kelas (2.05)', code: '2.05', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 30, name: 'Ruang Kelas (2.06)', code: '2.06', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 31, name: 'Ruang Kelas (2.07)', code: '2.07', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 32, name: 'Ruang Kelas (2.08)', code: '2.08', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 33, name: 'Ruang Kelas (2.09)', code: '2.09', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 24, name: 'Ruang Kelas (2.15)', code: '2.15', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 21, name: 'Ruang Kelas (2.16)', code: '2.16', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 22, name: 'Ruang Kelas (2.17)', code: '2.17', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 23, name: 'Ruang Kelas (2.18)', code: '2.18', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 25, name: 'Ruang Kelas (2.19)', code: '2.19', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 35, name: 'Ruang Kelas (2.20)', code: '2.20', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 36, name: 'Ruang Kelas (2.21)', code: '2.21', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 2, name: 'Ruang Kelas (2.23)', code: '2.23', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 3, name: 'Ruang Kelas (2.24)', code: '2.24', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 4, name: 'Ruang Kelas (2.25)', code: '2.25', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 5, name: 'Ruang Kelas (2.26)', code: '2.26', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 6, name: 'Ruang Kelas (2.27)', code: '2.27', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 7, name: 'Ruang Kelas (2.28)', code: '2.28', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 37, name: 'Ruang Kelas (2.32)', code: '2.32', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 38, name: 'Ruang Kelas (A-1.03)', code: 'A-1.03', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 39, name: 'Ruang Kelas (A-1.04)', code: 'A-1.04', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 12, name: 'Ruang Kelas (2.35)', code: '2.35', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 11, name: 'Ruang Kelas (2.36)', code: '2.36', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' },
                { id: 41, name: 'Ruang Kelas (2.37)', code: '2.37', building: 'Gedung A Lt. 2', type: 'Ruang Kelas', capacity: 40, active: true, note: '' }
            ],
            bookings: [
                mk(1001, 1, 0, 8, 11, 'APPROVED', people.nadia, 'Kuliah Tamu Fakultas Informatika', 180, 50),
                mk(1002, 13, 0, 13, 15, 'APPROVED', people.zahid, 'Rapat kelompok tugas besar PBO', 6, 30),
                mk(1003, 8, 0, 18, 20, 'PENDING', people.raka, 'Rapat koordinasi HIMA & kepanitiaan', 25, 6),
                mk(1011, 20, 0, 15, 18, 'APPROVED', people.salsa, 'Produksi konten video e-Learning', 12, 70),
                mk(1004, 1, 1, 9, 12, 'PENDING', people.zahid, 'Seminar kecil UKM Robotika', 140, 4),
                mk(1005, 1, 1, 10, 13, 'PENDING', people.salsa, 'Gladi bersih wisuda kampus', 220, 2),
                mk(1006, 122, 1, 15, 17, 'APPROVED', people.raka, 'Praktikum tambahan APDEV Lab', 28, 28),
                mk(1007, 124, 2, 13, 16, 'PENDING', people.zahid, 'Latihan presentasi tugas besar PBO', 10, 1),
                mk(1009, 16, 3, 8, 11, 'APPROVED', people.nadia, 'Latihan futsal UKM Olahraga', 30, 40),
                mk(1008, 9, -2, 9, 11, 'REJECTED', people.zahid, 'Belajar bersama persiapan UTS', 8, 72, 'Ruang dipakai rapat akreditasi prodi.'),
                mk(1010, 127, -5, 13, 15, 'CANCELLED', people.zahid, 'Eksperimen dataset Data Lab', 4, 140)
            ]
        };
    }

    function loadData() {
        const raw = storageGet(localStorage, STORE_KEY);
        if (raw) {
            try { return JSON.parse(raw); } catch { /* data rusak, buat ulang */ }
        }
        const fresh = seedData();
        storageSet(localStorage, STORE_KEY, JSON.stringify(fresh));
        return fresh;
    }

    function saveData() {
        storageSet(localStorage, STORE_KEY, JSON.stringify(state.data));
    }

    function loadSession() {
        try { return JSON.parse(storageGet(sessionStorage, SESSION_KEY)); } catch { return null; }
    }

    function saveSession(session) {
        if (session) storageSet(sessionStorage, SESSION_KEY, JSON.stringify(session));
        else storageRemove(sessionStorage, SESSION_KEY);
    }

    // ---------------------------------------------------------
    // State
    // ---------------------------------------------------------
    const state = {
        data: loadData(),
        session: loadSession(),
        facilitiesRemote: false,
        bookingsApiSource: 'Menghubungkan…',
        reportSummary: null,
        view: null,
        scheduleDate: todayISO(),
        scheduleMode: 'cards',
        scheduleQuery: '',
        scheduleBuilding: 'ALL',
        scheduleFloor: 'ALL',
        scheduleType: 'ALL',
        requestFilter: 'ALL',
        facilityQuery: '',
        facilityBuilding: 'ALL',
        facilityFloor: 'ALL',
        facilityType: 'ALL'
    };

    const app = document.getElementById('app');
    const layer = document.getElementById('layer');
    const modal = document.getElementById('modal');

    const me = () => state.session.user;
    const isAdmin = () => !!state.session && state.session.user.role === 'ADMIN';
    const isLecturer = () => !!state.session && state.session.user.role === 'LECTURER';
    const isStudent = () => !!state.session && state.session.user.role === 'STUDENT';
    const roleLabel = (role) => role === 'ADMIN' ? 'Admin' : role === 'LECTURER' ? 'Dosen' : 'Mahasiswa';
    const facilityById = (id) => state.data.facilities.find((f) => f.id === id);
    const bookingById = (id) => state.data.bookings.find((b) => b.id === id);
    const isLive = (b) => b.status === 'PENDING' || b.status === 'APPROVED';
    const overlaps = (a, b) => a.facilityId === b.facilityId && a.date === b.date && a.start < b.end && b.start < a.end;

    function conflictsFor(candidate, statuses = ['PENDING', 'APPROVED']) {
        return state.data.bookings.filter((b) => b.id !== candidate.id && statuses.includes(b.status) && overlaps(b, candidate));
    }

    // Jadwal Mata Kuliah Sirama (Telkom University Surabaya)
    const COURSES = Array.isArray(window.CAMPUSBOOK_COURSES) ? window.CAMPUSBOOK_COURSES : [];

    function coursesForRoomOnDate(roomCode, dateStr) {
        if (!roomCode || !dateStr) return [];
        const dow = parseDate(dateStr).getDay();
        return COURSES
            .filter((c) => c[0] === roomCode && c[1] === dow)
            .map((c, idx) => ({
                id: `c-${roomCode}-${dow}-${idx}`,
                roomCode: c[0],
                day: c[1],
                start: c[2],
                end: c[3],
                name: c[4],
                rombel: c[5],
                dosen: c[6]
            }))
            .sort((a, b) => a.start - b.start || a.end - b.end);
    }

    function lastCourseEnd(roomCode, dateStr) {
        const list = coursesForRoomOnDate(roomCode, dateStr);
        return list.length ? Math.max(...list.map((c) => c.end)) : null;
    }

    function liveCourseNow(roomCode, dateStr) {
        if (dateStr !== todayISO()) return null;
        const now = new Date();
        const nowH = now.getHours() + now.getMinutes() / 60;
        return coursesForRoomOnDate(roomCode, dateStr).find((c) => nowH >= c.start && nowH < c.end) || null;
    }

    function courseConflictsFor(facilityId, dateStr, start, end) {
        const f = facilityById(facilityId);
        if (!f) return [];
        return coursesForRoomOnDate(f.code, dateStr).filter((c) => c.start < end && start < c.end);
    }

    const nextId = (list, min) => Math.max(min, ...list.map((x) => x.id)) + 1;

    function parseBuildingGroup(building) {
        const text = String(building || '').trim();
        if (/^Gedung\s+A\b/i.test(text)) return 'Gedung A';
        if (/^Gedung\s+B\b/i.test(text)) return 'Gedung B';
        if (/^Gedung\s+C\b/i.test(text)) return 'Gedung C SBS';
        if (/^Lantai\s+Dasar$/i.test(text)) return 'Area Luar';
        return text || 'Lainnya';
    }

    function parseFloor(building) {
        const text = String(building || '').trim();
        if (/Lantai\s+Dasar/i.test(text)) return 'Lantai Dasar';
        const m = text.match(/(?:Lt\.?|Lantai)\s*(\d+)/i);
        if (m) return `Lantai ${m[1]}`;
        if (/^Gedung\s+B\b/i.test(text)) return 'Lantai 1';
        return '';
    }

    function buildingOptions() {
        const order = ['Gedung A', 'Gedung B', 'Gedung C SBS', 'Area Luar'];
        const found = [...new Set(state.data.facilities.map((f) => parseBuildingGroup(f.building)))];
        return found.sort((a, b) => {
            const ia = order.indexOf(a);
            const ib = order.indexOf(b);
            if (ia !== -1 && ib !== -1) return ia - ib;
            if (ia !== -1) return -1;
            if (ib !== -1) return 1;
            return a.localeCompare(b);
        });
    }

    function floorOptions(buildingFilter) {
        const order = ['Lantai Dasar', 'Lantai 1', 'Lantai 2', 'Lantai 3', 'Lantai 4', 'Lantai 5'];
        const found = [...new Set(state.data.facilities
            .filter((f) => buildingFilter === 'ALL' || parseBuildingGroup(f.building) === buildingFilter)
            .map((f) => parseFloor(f.building))
            .filter(Boolean))];
        return found.sort((a, b) => {
            const ia = order.indexOf(a);
            const ib = order.indexOf(b);
            if (ia !== -1 && ib !== -1) return ia - ib;
            return a.localeCompare(b);
        });
    }

    function matchesFacilityFilter(f, { query, building, floor, type }) {
        if (building !== 'ALL' && parseBuildingGroup(f.building) !== building) return false;
        if (floor !== 'ALL' && parseFloor(f.building) !== floor) return false;
        if (type !== 'ALL' && f.type !== type) return false;
        const q = String(query || '').trim().toLowerCase();
        if (q && !`${f.name} ${f.code} ${f.building} ${f.type}`.toLowerCase().includes(q)) return false;
        return true;
    }

    async function syncFacilitiesFromApi() {
        try {
            const res = await fetch('api/facilities/index.php');
            const type = res.headers.get('content-type') || '';
            if (!res.ok || !type.includes('application/json')) return false;
            const json = await res.json();
            if (!json.success || !Array.isArray(json.data)) return false;

            state.facilitiesRemote = true;
            state.data.facilities = json.data.map((row) => {
                if (row.type && !FACILITY_TYPES.includes(row.type)) FACILITY_TYPES.push(row.type);
                return {
                    id: Number(row.id),
                    name: row.name,
                    code: `F-${pad(row.id)}`,
                    building: row.description || row.type,
                    type: row.type,
                    capacity: Number(row.capacity),
                    active: Boolean(Number(row.active)),
                    note: row.description || ''
                };
            });
            if (state.session && $('#page')) renderPage();
            return true;
        } catch {
            state.facilitiesRemote = false;
            return false;
        }
    }

    function toSqlDateTime(dateStr, hourVal) {
        const whole = Math.floor(hourVal);
        const mins = Math.round((hourVal - whole) * 60);
        return `${dateStr} ${pad(whole)}:${pad(mins)}:00`;
    }

    async function syncBookingsFromApi() {
        try {
            const res = await fetch('api/bookings/history.php');
            const type = res.headers.get('content-type') || '';
            if (!res.ok || !type.includes('application/json')) {
                state.bookingsApiSource = 'Data demo lokal';
                return false;
            }
            const json = await res.json();
            if (json.success && json.data) {
                state.bookingsApiSource = json.data.source === 'mysql'
                    ? 'Server PHP · MySQL (history.php)'
                    : 'Server PHP · REST API (history.php)';
            }
            if (isAdmin()) {
                const sumRes = await fetch('api/reports/summary.php', {
                    headers: { 'X-User-Role': 'ADMIN' }
                });
                if (sumRes.ok) {
                    const sumJson = await sumRes.json();
                    if (sumJson.success && sumJson.data) {
                        state.reportSummary = sumJson.data;
                    }
                }
            }
            if (state.session && $('#page') && (state.view === 'akun' || state.view === 'antrean')) {
                renderPage();
            }
            return true;
        } catch {
            state.bookingsApiSource = 'Mode offline · localStorage';
            return false;
        }
    }

    async function persistBookingCreateApi(booking) {
        try {
            await fetch('api/bookings/index.php', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'X-User-Role': me().role },
                body: JSON.stringify({
                    id: booking.id,
                    student_id: me().id || 1,
                    facility_id: booking.facilityId,
                    start_time: toSqlDateTime(booking.date, booking.start),
                    end_time: toSqlDateTime(booking.date, booking.end),
                    purpose: booking.purpose,
                    is_makeup_class: !!booking.isMakeupClass
                })
            });
            syncBookingsFromApi();
        } catch { /* fallback lokal sudah tersimpan */ }
    }

    async function persistBookingStatusApi(bookingId, status, reason = '') {
        try {
            await fetch(`api/bookings/index.php?id=${bookingId}`, {
                method: 'PUT',
                headers: { 'Content-Type': 'application/json', 'X-User-Role': me().role },
                body: JSON.stringify({
                    id: bookingId,
                    status,
                    rejection_reason: reason
                })
            });
            syncBookingsFromApi();
        } catch { /* fallback lokal sudah tersimpan */ }
    }

    function statusTag(status) {
        return `<span class="status s-${status.toLowerCase()}"><i></i>${STATUS_LABEL[status]}</span>`;
    }

    // ---------------------------------------------------------
    // Toast, drawer, modal
    // ---------------------------------------------------------
    function toast(message) {
        const el = document.getElementById('toast');
        el.textContent = message;
        el.classList.add('show');
        clearTimeout(toast.timer);
        toast.timer = setTimeout(() => el.classList.remove('show'), 2800);
    }

    function openDrawer({ title, subtitle = '', body, footer = '' }) {
        layer.innerHTML = `
            <div class="scrim" data-close></div>
            <aside class="drawer" role="dialog" aria-modal="true" aria-labelledby="drawerTitle" tabindex="-1">
                <header class="drawer-head">
                    <div>
                        <h2 id="drawerTitle">${title}</h2>
                        ${subtitle ? `<p>${subtitle}</p>` : ''}
                    </div>
                    <button type="button" class="icon-btn" data-close aria-label="Tutup">${ICON.close}</button>
                </header>
                <div class="drawer-body">${body}</div>
                ${footer ? `<footer class="drawer-foot">${footer}</footer>` : ''}
            </aside>`;
        layer.hidden = false;
        requestAnimationFrame(() => layer.classList.add('open'));
        $$('[data-close]', layer).forEach((el) => el.addEventListener('click', closeDrawer));
        $('.drawer', layer).focus();
    }

    function closeDrawer() {
        if (layer.hidden) return;
        layer.classList.remove('open');
        setTimeout(() => {
            if (!layer.classList.contains('open')) {
                layer.hidden = true;
                layer.innerHTML = '';
            }
        }, 180);
    }

    function openModal({ title, body, footer, onCancel }) {
        modal.innerHTML = `
            <div class="scrim" data-mclose></div>
            <div class="modal" role="alertdialog" aria-modal="true" aria-labelledby="modalTitle" tabindex="-1">
                <h2 id="modalTitle">${title}</h2>
                <div class="modal-body">${body}</div>
                <div class="modal-foot">${footer}</div>
            </div>`;
        modal.hidden = false;
        modal.cancel = onCancel;
        requestAnimationFrame(() => modal.classList.add('open'));
        $$('[data-mclose]', modal).forEach((el) => el.addEventListener('click', () => onCancel && onCancel()));
        $('.modal', modal).focus();
    }

    function closeModal() {
        modal.classList.remove('open');
        modal.cancel = null;
        setTimeout(() => {
            if (!modal.classList.contains('open')) {
                modal.hidden = true;
                modal.innerHTML = '';
            }
        }, 150);
    }

    function confirmDialog({ title, message, confirmText = 'Lanjutkan', danger = false }) {
        return new Promise((resolve) => {
            let done = false;
            const finish = (value) => {
                if (done) return;
                done = true;
                closeModal();
                resolve(value);
            };
            openModal({
                title,
                body: `<p>${message}</p>`,
                footer: `
                    <button type="button" class="btn" data-mclose>Batal</button>
                    <button type="button" class="btn ${danger ? 'btn-danger' : 'btn-primary'}" id="mOk">${confirmText}</button>`,
                onCancel: () => finish(false)
            });
            $('#mOk', modal).addEventListener('click', () => finish(true));
        });
    }

    function rejectDialog(b) {
        const f = facilityById(b.facilityId);
        let preset = 0;
        if (b.people > f.capacity) preset = 1;
        else if (!f.active) preset = 2;

        return new Promise((resolve) => {
            let done = false;
            const finish = (value) => {
                if (done) return;
                done = true;
                closeModal();
                resolve(value);
            };
            openModal({
                title: `Tolak pengajuan #${b.id}`,
                body: `
                    <p class="muted small">${esc(f.name)} · ${dateShort(b.date)} · ${timeRange(b)} · ${esc(b.name)}</p>
                    <fieldset class="radios">
                        ${REJECT_PRESETS.map((r, i) => `
                            <label class="radio"><input type="radio" name="rr" value="${esc(r)}" ${i === preset ? 'checked' : ''}> ${esc(r)}</label>`).join('')}
                        <label class="radio"><input type="radio" name="rr" value="__other"> Alasan lain</label>
                    </fieldset>
                    <textarea id="rrText" class="input" rows="3" maxlength="200" placeholder="Keterangan tambahan untuk pemohon (opsional)"></textarea>
                    <small class="field-err" id="rrErr"></small>`,
                footer: `
                    <button type="button" class="btn" data-mclose>Batal</button>
                    <button type="button" class="btn btn-danger" id="mOk">Tolak pengajuan</button>`,
                onCancel: () => finish(null)
            });

            const text = $('#rrText', modal);
            $$('input[name="rr"]', modal).forEach((r) => r.addEventListener('change', () => {
                if (r.value === '__other' && r.checked) text.focus();
            }));

            $('#mOk', modal).addEventListener('click', () => {
                const choice = $('input[name="rr"]:checked', modal).value;
                const extra = text.value.trim();
                if (choice === '__other' && extra.length < 5) {
                    $('#rrErr', modal).textContent = 'Tuliskan alasan penolakan (minimal 5 karakter).';
                    text.classList.add('invalid');
                    text.focus();
                    return;
                }
                const reason = choice === '__other' ? extra : (extra ? `${choice}. ${extra}` : `${choice}.`);
                finish(reason);
            });
        });
    }

    // ---------------------------------------------------------
    // Autentikasi
    // ---------------------------------------------------------
    async function authenticate(email, password) {
        try {
            const res = await fetch('api/auth/login.php', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ email, password })
            });
            const type = res.headers.get('content-type') || '';
            if (!type.includes('application/json')) throw new Error('Respons bukan JSON');
            const data = await res.json();
            if (!res.ok || !data.success) {
                return { ok: false, message: data.message || 'Email atau kata sandi tidak sesuai.' };
            }
            return {
                ok: true,
                user: data.user,
                source: data.source === 'mysql' ? 'Server PHP · MySQL' : 'Server PHP · akun demo'
            };
        } catch {
            // Halaman dibuka tanpa server PHP: gunakan akun demo di browser.
            const found = DEMO_USERS.find((u) => u.email === email);
            if (!found || found.password !== password) {
                return { ok: false, message: 'Email atau kata sandi tidak sesuai.' };
            }
            const { password: _omit, ...user } = found;
            return { ok: true, user, source: 'Mode offline · tanpa server' };
        }
    }

    async function logout() {
        try { await fetch('api/auth/logout.php', { method: 'POST' }); } catch { /* tetap keluar */ }
        closeDrawer();
        state.session = null;
        saveSession(null);
        history.replaceState(null, '', location.pathname + location.search);
        renderLogin();
        toast('Kamu sudah keluar.');
    }

    // ---------------------------------------------------------
    // Router
    // ---------------------------------------------------------
    const allowedViews = () => VIEWS[me().role].map((v) => v.id);
    const defaultView = () => (isAdmin() ? 'antrean' : 'jadwal');
    const currentRoute = () => location.hash.replace(/^#\/?/, '').split(/[?/]/)[0];

    function route() {
        if (!state.session) {
            renderLogin();
            return;
        }
        let view = currentRoute();
        if (!allowedViews().includes(view)) {
            if (ALL_VIEWS.includes(view)) {
                toast('Halaman itu tidak tersedia untuk peranmu.');
            }
            view = defaultView();
            history.replaceState(null, '', `#/${view}`);
        }
        state.view = view;
        closeDrawer();
        if (!$('#page')) renderShell();
        else renderPage();
    }

    window.addEventListener('hashchange', route);

    // ---------------------------------------------------------
    // Halaman login
    // ---------------------------------------------------------
    function renderLogin() {
        document.title = 'Masuk · CampusBook';
        const remembered = storageGet(localStorage, REMEMBER_KEY) || '';

        app.innerHTML = `
            <div class="login">
                <aside class="login-side">
                    <span class="brand">${BRAND_LOCKUP}</span>

                    <div class="login-hero">
                        <span class="kicker">Layanan Sarana &amp; Prasarana</span>
                        <h1>Peminjaman ruang &amp; laboratorium kampus dalam satu tempat.</h1>
                        <p>Cek ketersediaan ruang kelas, laboratorium Gedung C SBS, ruang rapat, hingga Aula G.21 dan ajukan jadwal tanpa bentrok.</p>
                    </div>

                    <div class="login-buildings">
                        <div class="bldg-chip"><strong>Gedung A</strong><span>Aula, Kelas &amp; Rapat</span></div>
                        <div class="bldg-chip"><strong>Gedung B</strong><span>Kelas &amp; Inkubasi</span></div>
                        <div class="bldg-chip"><strong>Gedung C SBS</strong><span>Lab Lantai 1–5</span></div>
                    </div>
                </aside>

                <div class="login-right">
                    <div class="login-main">
                        <form class="login-form" id="loginForm" novalidate>
                            <h2>Masuk ke CampusBook</h2>
                            <p class="lede">Gunakan akun mahasiswa, dosen, atau admin sarana prasarana.</p>

                            <div class="form-alert" id="loginAlert" role="alert" hidden></div>

                            <div class="field">
                                <label for="lgEmail">Email kampus</label>
                                <input id="lgEmail" class="input" type="email" autocomplete="username" placeholder="nama@campusbook.ac.id" value="${esc(remembered)}">
                                <small class="field-err" id="lgEmailErr"></small>
                            </div>

                            <div class="field">
                                <label for="lgPass">Kata sandi</label>
                                <div class="pw-wrap">
                                    <input id="lgPass" class="input" type="password" autocomplete="current-password">
                                    <button type="button" class="pw-toggle" id="lgToggle">Tampilkan</button>
                                </div>
                                <small class="caps" id="lgCaps" hidden>Caps Lock sedang aktif</small>
                                <small class="field-err" id="lgPassErr"></small>
                            </div>

                            <label class="check"><input type="checkbox" id="lgRemember" ${remembered ? 'checked' : ''}> Ingat email di perangkat ini</label>

                            <button class="btn btn-primary btn-block" type="submit" id="lgSubmit">Masuk</button>

                            <details class="demo">
                                <summary>Akun untuk pengujian</summary>
                                <div class="demo-list">
                                    ${DEMO_USERS.map((u) => `
                                        <div class="demo-row">
                                            <div>
                                                <strong>${roleLabel(u.role)}</strong>
                                                <code>${u.email} · ${u.password}</code>
                                            </div>
                                            <button type="button" class="btn btn-sm" data-demo="${u.email}">Pakai</button>
                                        </div>`).join('')}
                                </div>
                            </details>
                        </form>
                    </div>

                    <footer class="login-foot">
                        <span>&copy; 2026 CampusBook · Telkom University Surabaya</span>
                        <span>Tugas Besar PBO</span>
                    </footer>
                </div>
            </div>`;

        const form = $('#loginForm');
        const email = $('#lgEmail');
        const pass = $('#lgPass');
        const alertBox = $('#loginAlert');

        const setErr = (input, errId, msg) => {
            $(errId).textContent = msg || '';
            input.classList.toggle('invalid', !!msg);
        };

        email.addEventListener('input', () => setErr(email, '#lgEmailErr', ''));
        pass.addEventListener('input', () => setErr(pass, '#lgPassErr', ''));

        const capsCheck = (e) => {
            if (e.getModifierState) $('#lgCaps').hidden = !e.getModifierState('CapsLock');
        };
        pass.addEventListener('keydown', capsCheck);
        pass.addEventListener('keyup', capsCheck);
        pass.addEventListener('blur', () => { $('#lgCaps').hidden = true; });

        $('#lgToggle').addEventListener('click', (e) => {
            const show = pass.type === 'password';
            pass.type = show ? 'text' : 'password';
            e.currentTarget.textContent = show ? 'Sembunyikan' : 'Tampilkan';
            pass.focus();
        });

        $$('[data-demo]').forEach((btn) => btn.addEventListener('click', () => {
            const u = DEMO_USERS.find((x) => x.email === btn.dataset.demo);
            email.value = u.email;
            pass.value = u.password;
            setErr(email, '#lgEmailErr', '');
            setErr(pass, '#lgPassErr', '');
            alertBox.hidden = true;
            $('#lgSubmit').focus();
        }));

        (remembered ? pass : email).focus();

        form.addEventListener('submit', async (e) => {
            e.preventDefault();
            alertBox.hidden = true;

            const ev = email.value.trim().toLowerCase();
            const pv = pass.value;
            let valid = true;

            if (!ev) { setErr(email, '#lgEmailErr', 'Email wajib diisi.'); valid = false; }
            else if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(ev)) { setErr(email, '#lgEmailErr', 'Format email belum benar.'); valid = false; }

            if (!pv) { setErr(pass, '#lgPassErr', 'Kata sandi wajib diisi.'); valid = false; }
            else if (pv.length < 6) { setErr(pass, '#lgPassErr', 'Kata sandi minimal 6 karakter.'); valid = false; }

            if (!valid) {
                const firstInvalid = form.querySelector('.invalid');
                if (firstInvalid) firstInvalid.focus();
                return;
            }

            const btn = $('#lgSubmit');
            btn.disabled = true;
            btn.textContent = 'Memeriksa…';
            const result = await authenticate(ev, pv);
            btn.disabled = false;
            btn.textContent = 'Masuk';

            if (!result.ok) {
                alertBox.textContent = result.message;
                alertBox.hidden = false;
                pass.select();
                return;
            }

            if ($('#lgRemember').checked) storageSet(localStorage, REMEMBER_KEY, ev);
            else storageRemove(localStorage, REMEMBER_KEY);

            state.session = { user: result.user, source: result.source, loginAt: Date.now() };
            saveSession(state.session);
            history.replaceState(null, '', `#/${defaultView()}`);
            route();
            toast(`Selamat datang, ${firstName(result.user.name)}.`);
        });
    }

    // ---------------------------------------------------------
    // Kerangka aplikasi
    // ---------------------------------------------------------
    function renderShell() {
        const u = me();
        const admin = isAdmin();
        const nav = VIEWS[u.role].filter((v) => !v.hidden);
        const navIcons = { jadwal: ICON.calendar, pengajuan: ICON.list, antrean: ICON.inbox, fasilitas: ICON.building };

        app.innerHTML = `
            <div class="shell">
                <aside class="sidebar" id="sidebar" aria-label="Navigasi utama">
                    <div class="side-brand">
                        <a class="brand" href="#/${defaultView()}">${BRAND_LOCKUP}</a>
                    </div>

                    <div class="side-section">
                        <div class="side-label">Menu</div>
                        <nav class="side-nav">
                            ${nav.map((v) => `
                                <a class="side-link" href="#/${v.id}" data-view="${v.id}">
                                    ${navIcons[v.id] || ''}
                                    <span>${v.label}</span>
                                    ${v.id === 'antrean' ? '<span class="count" id="queueCount" hidden></span>' : ''}
                                </a>`).join('')}
                        </nav>
                    </div>

                    <div class="side-section">
                        <div class="side-label">Gedung Kampus</div>
                        <div class="side-nav" id="sideBuildings"></div>
                    </div>

                    <div class="side-foot">
                        <a class="side-user" href="#/akun">
                            <span class="avatar ${admin ? 'admin' : isLecturer() ? 'lecturer' : ''}">${esc(initials(u.name))}</span>
                            <span class="side-user-info">
                                <strong>${esc(u.name)}</strong>
                                <span>${admin ? `Admin · ${esc(u.nip)}` : isLecturer() ? `Dosen · ${esc(u.nip)}` : `Mahasiswa · ${esc(u.nim)}`}</span>
                            </span>
                        </a>
                        <div class="side-foot-actions">
                            <button type="button" class="btn btn-sm btn-ghost" id="sideReset">Reset</button>
                            <button type="button" class="btn btn-sm btn-danger-outline" id="sideLogout">Keluar</button>
                        </div>
                    </div>
                </aside>

                <div class="main-col">
                    <header class="mobile-bar">
                        <button type="button" class="icon-btn" id="mobMenuBtn" aria-label="Buka menu">${ICON.menu}</button>
                        <a class="brand" href="#/${defaultView()}">${BRAND_LOCKUP}</a>
                        <a class="avatar ${admin ? 'admin' : isLecturer() ? 'lecturer' : ''}" href="#/akun" style="text-decoration:none">${esc(initials(u.name))}</a>
                    </header>
                    <main class="page" id="page"></main>
                </div>
            </div>`;

        $('#sideReset').addEventListener('click', resetDemo);
        $('#sideLogout').addEventListener('click', logout);
        $('#mobMenuBtn').addEventListener('click', (e) => {
            e.stopPropagation();
            $('#sidebar').classList.toggle('open');
        });

        renderPage();
    }

    function renderSidebarBuildings() {
        const box = $('#sideBuildings');
        if (!box) return;
        const groups = buildingOptions();
        const total = state.data.facilities.length;
        const isSched = state.view === 'jadwal';

        box.innerHTML = `
            <button type="button" class="side-link ${isSched && state.scheduleBuilding === 'ALL' ? 'on' : ''}" data-side-bldg="ALL">
                <span>Semua Gedung</span>
                <span class="pill-num">${total}</span>
            </button>
            ${groups.map((g) => {
                const cnt = state.data.facilities.filter((f) => parseBuildingGroup(f.building) === g).length;
                return `
                    <button type="button" class="side-link ${isSched && state.scheduleBuilding === g ? 'on' : ''}" data-side-bldg="${esc(g)}">
                        <span>${esc(g)}</span>
                        <span class="pill-num">${cnt}</span>
                    </button>`;
            }).join('')}`;

        $$('[data-side-bldg]', box).forEach((btn) => btn.addEventListener('click', () => {
            state.scheduleBuilding = btn.dataset.sideBldg;
            state.scheduleFloor = 'ALL';
            closeMenu();
            if (state.view !== 'jadwal') {
                location.hash = '#/jadwal';
            } else {
                renderPage();
            }
        }));
    }

    function closeMenu() {
        const sb = $('#sidebar');
        if (sb) sb.classList.remove('open');
    }

    function renderPage() {
        const page = $('#page');
        if (!page) return;
        closeMenu();

        $$('.side-link[data-view]').forEach((a) => a.classList.toggle('on', a.dataset.view === state.view));
        renderSidebarBuildings();

        const qc = $('#queueCount');
        if (qc) {
            const n = state.data.bookings.filter((b) => b.status === 'PENDING').length;
            qc.textContent = n;
            qc.hidden = n === 0;
        }

        const pages = {
            jadwal: ['Jadwal', renderSchedule],
            pengajuan: ['Pengajuan saya', renderRequests],
            antrean: ['Antrean', renderQueue],
            fasilitas: ['Fasilitas', renderFacilities],
            akun: ['Akun', renderAccount]
        };
        const [title, render] = pages[state.view];
        document.title = `${title} · CampusBook`;
        render(page);
    }

    async function resetDemo() {
        const ok = await confirmDialog({
            title: 'Reset data demo?',
            message: 'Semua pengajuan dan perubahan fasilitas yang kamu buat di browser ini akan dikembalikan ke data awal.',
            confirmText: 'Reset data',
            danger: true
        });
        if (!ok) return;
        state.data = seedData();
        saveData();
        renderPage();
        toast('Data demo sudah dikembalikan ke awal.');
    }

    // ---------------------------------------------------------
    // Jadwal (timeline harian)
    // ---------------------------------------------------------
    function renderSchedule(page) {
        const admin = isAdmin();
        const myEmail = me().email;
        const today = todayISO();
        const date = state.scheduleDate;
        const base = parseDate(date);
        const monday = addDays(base, -((base.getDay() + 6) % 7));
        const days = Array.from({ length: 7 }, (_, i) => isoDate(addDays(monday, i)));
        const live = state.data.bookings.filter(isLive);
        const dayBookings = live.filter((b) => b.date === date);

        const now = new Date();
        const nowH = now.getHours() + now.getMinutes() / 60;
        const showNow = date === today && nowH >= OPEN_HOUR && nowH <= CLOSE_HOUR;
        const pct = (h) => ((h - OPEN_HOUR) / SPAN) * 100;

        const weekMonths = [...new Set(days.map((d) => { const x = parseDate(d); return `${MON_LONG[x.getMonth()]} ${x.getFullYear()}`; }))];
        const buildings = buildingOptions();
        const floors = floorOptions(state.scheduleBuilding);
        if (state.scheduleFloor !== 'ALL' && !floors.includes(state.scheduleFloor)) {
            state.scheduleFloor = 'ALL';
        }

        const row = (f, index) => {
            const fb = dayBookings.filter((b) => b.facilityId === f.id).sort((a, b) => a.start - b.start || a.end - b.end);
            const fc = coursesForRoomOnDate(f.code, date);
            const lastEnd = fc.length ? Math.max(...fc.map((c) => c.end)) : null;

            // Gabungkan jadwal kuliah dan peminjaman agar blok yang tumpang-tindih tersusun rapi di lajur berbeda.
            const combined = [
                ...fc.map((c) => ({ kind: 'course', item: c, start: c.start, end: c.end, key: c.id })),
                ...fb.map((b) => ({ kind: 'booking', item: b, start: b.start, end: b.end, key: `b-${b.id}` }))
            ].sort((a, b) => a.start - b.start || a.end - b.end);

            const laneEnds = [];
            const laneOf = new Map();
            combined.forEach((ev) => {
                let lane = laneEnds.findIndex((end) => end <= ev.start);
                if (lane === -1) { lane = laneEnds.length; laneEnds.push(0); }
                laneEnds[lane] = ev.end;
                laneOf.set(ev.key, lane);
            });
            const lanes = Math.max(1, laneEnds.length);
            const canBook = !admin && f.active && date >= today;
            const student = isStudent();

            let slots = '';
            if (canBook) {
                slots = `<div class="slots">${Array.from({ length: SPAN }, (_, i) => {
                    const h = OPEN_HOUR + i;
                    const past = date === today && (h + 1) <= nowH;
                    const takenBooking = fb.some((b) => h < b.end && (h + 1) > b.start);
                    const fullCourse = fc.some((c) => c.start <= h && c.end >= h + 1);
                    const lockedForStudent = student && lastEnd !== null && (h + 1) <= lastEnd;

                    // Jika matkul selesai di tengah jam (cth. 16.30), izinkan klik jam 16 dengan start 16.30
                    let clickStart = h;
                    if (student && lastEnd !== null && h < lastEnd && lastEnd < h + 1) {
                        clickStart = lastEnd;
                    } else if (!student) {
                        const endingCourse = fc.find((c) => c.end > h && c.end < h + 1);
                        if (endingCourse) clickStart = endingCourse.end;
                    }
                    const overlapsAfterSnap = fc.some((c) => clickStart >= c.start && clickStart < c.end)
                        || fb.some((b) => clickStart >= b.start && clickStart < b.end);
                    const disabled = past || takenBooking || fullCourse || lockedForStudent || overlapsAfterSnap || (date === today && clickStart <= nowH);
                    const titleAttr = lockedForStudent
                        ? ` title="Mahasiswa hanya dapat meminjam setelah seluruh mata kuliah selesai (${hourLabel(lastEnd)})"`
                        : '';
                    return `<button type="button" class="slot${lockedForStudent ? ' slot-locked' : ''}" data-fid="${f.id}" data-hour="${clickStart}" data-label="${hourLabel(clickStart)}" ${disabled ? 'disabled' : ''}${titleAttr} aria-label="Ajukan ${esc(f.name)} pukul ${hourLabel(clickStart)}"></button>`;
                }).join('')}</div>`;
            }

            const blocks = combined.map((ev) => {
                const lane = laneOf.get(ev.key);
                const vertical = lanes > 1
                    ? `;top:calc(6px + (100% - 12px) * ${lane} / ${lanes});bottom:auto;height:calc((100% - 12px) / ${lanes} - 3px)`
                    : '';
                const visStart = Math.max(OPEN_HOUR, ev.start);
                const visEnd = Math.min(CLOSE_HOUR, ev.end);
                const style = `left:calc(${pct(visStart)}% + 2px);width:calc(${((visEnd - visStart) / SPAN) * 100}% - 4px)${vertical}`;

                if (ev.kind === 'course') {
                    const c = ev.item;
                    const isLiveNow = date === today && nowH >= c.start && nowH < c.end;
                    const cls = `blk-course${isLiveNow ? ' is-live' : ''}${lanes > 1 ? ' stacked' : ''}`;
                    const tip = `${hourLabel(c.start)}–${hourLabel(c.end)} · Kuliah: ${c.name} (${c.rombel}) · Dosen: ${c.dosen}`;
                    return `<button type="button" class="blk ${cls}" data-course="${esc(c.id)}" data-fid="${f.id}" style="${style}" title="${esc(tip)}"><b>${isLiveNow ? '<i class="live-dot"></i>' : ''}${hourLabel(c.start)}–${hourLabel(c.end)}</b><span>${esc(c.name)} · ${esc(c.rombel)}</span></button>`;
                }

                const b = ev.item;
                const mine = b.email === myEmail;
                const open = admin || mine;
                const cls = (mine ? `blk-mine${b.status === 'PENDING' ? ' is-pending' : ''}` : (b.status === 'APPROVED' ? 'blk-approved' : 'blk-pending')) + (lanes > 1 ? ' stacked' : '');
                const text = open ? esc(b.purpose) : (b.status === 'APPROVED' ? 'Terpakai' : 'Sedang diajukan');
                const tip = `${timeRange(b)} · ${STATUS_LABEL[b.status]}${open ? ` · ${b.purpose}` : ''}`;
                return open
                    ? `<button type="button" class="blk ${cls}" data-booking="${b.id}" style="${style}" title="${esc(tip)}"><b>${timeRange(b)}</b><span>${text}</span></button>`
                    : `<div class="blk ${cls}" style="${style}" title="${esc(tip)}"><b>${timeRange(b)}</b><span>${text}</span></div>`;
            }).join('');

            const off = f.active ? '' : `<div class="blk blk-off"><span>Tidak dapat dipinjam${f.note ? ` · ${esc(f.note)}` : ''}</span></div>`;
            const nowLine = showNow ? `<div class="now${index === 0 ? ' dot' : ''}" style="left:${pct(nowH)}%"></div>` : '';

            return `
                <div class="tl-row ${f.active ? '' : 'inactive'}">
                    <div class="tl-room">
                        <strong title="${esc(f.name)}">${esc(f.name)}</strong>
                        <span>${esc(f.code)} · ${esc(f.building)} · ${f.capacity} orang</span>
                    </div>
                    <div class="tl-track" style="min-height:${60 + (lanes - 1) * 46}px">${slots}${blocks}${off}${nowLine}</div>
                </div>`;
        };

        const cardItem = (f) => {
            const fb = dayBookings.filter((b) => b.facilityId === f.id).sort((a, b) => a.start - b.start);
            const fc = coursesForRoomOnDate(f.code, date);
            const liveC = liveCourseNow(f.code, date);
            const lastEnd = fc.length ? Math.max(...fc.map((c) => c.end)) : null;
            const student = isStudent();

            const segs = Array.from({ length: SPAN }, (_, i) => {
                if (!f.active) return '<i class="rc-seg off"></i>';
                const h = OPEN_HOUR + i;
                const courseHit = fc.find((c) => h < c.end && (h + 1) > c.start);
                if (courseHit) return `<i class="rc-seg course" title="${hourLabel(courseHit.start)}–${hourLabel(courseHit.end)} Kuliah: ${esc(courseHit.name)} (${esc(courseHit.rombel)})"></i>`;
                const hit = fb.find((b) => h < b.end && (h + 1) > b.start);
                if (!hit) return `<i class="rc-seg free" title="${hourLabel(h)} tersedia"></i>`;
                if (hit.email === myEmail) return `<i class="rc-seg mine" title="${hourLabel(h)} milikmu"></i>`;
                if (hit.status === 'PENDING') return `<i class="rc-seg pend" title="${hourLabel(h)} menunggu"></i>`;
                return `<i class="rc-seg used" title="${hourLabel(h)} terpakai"></i>`;
            }).join('');

            let badge;
            if (!f.active) {
                badge = '<span class="rc-badge rc-off">Tidak tersedia</span>';
            } else if (liveC) {
                badge = '<span class="rc-badge rc-live"><i></i>LIVE · Kuliah</span>';
            } else if (fc.length && fb.length) {
                badge = `<span class="rc-badge rc-course">${fc.length} matkul · ${fb.length} pinjam</span>`;
            } else if (fc.length) {
                badge = `<span class="rc-badge rc-course">${fc.length} matkul</span>`;
            } else if (fb.length) {
                badge = `<span class="rc-badge rc-busy">${fb.length} jadwal terisi</span>`;
            } else {
                badge = '<span class="rc-badge rc-ok">Tersedia</span>';
            }

            let liveStrip = '';
            if (f.active && liveC) {
                liveStrip = `
                    <div class="rc-live-bar">
                        <span class="rc-live-label">Dipakai mata kuliah sekarang</span>
                        <strong>${esc(liveC.name)}</strong>
                        <span class="num">${esc(liveC.rombel)} · ${hourLabel(liveC.start)}–${hourLabel(liveC.end)} · ${esc(liveC.dosen)}</span>
                    </div>`;
            } else if (f.active && fc.length) {
                const nextOrFirst = (date === today ? fc.find((c) => c.end > nowH) : null) || fc[0];
                liveStrip = `
                    <div class="rc-course-strip">
                        <strong title="${esc(nextOrFirst.name)}">${esc(nextOrFirst.name)}</strong>
                        <span class="num">${hourLabel(nextOrFirst.start)}–${hourLabel(nextOrFirst.end)} · ${esc(nextOrFirst.rombel)}${fc.length > 1 ? ` · +${fc.length - 1} sesi lain` : ''}</span>
                    </div>`;
            }

            let summary;
            if (!f.active) {
                summary = esc(f.note || 'Sedang nonaktif');
            } else if (student && lastEnd !== null) {
                summary = lastEnd >= CLOSE_HOUR
                    ? 'Kuliah hingga malam'
                    : `Mahasiswa mulai ${hourLabel(lastEnd)}`;
            } else if (fc.length) {
                summary = `Kuliah selesai ${hourLabel(lastEnd)}`;
            } else if (fb.length === 0) {
                summary = `Kosong ${hourLabel(OPEN_HOUR)}–${hourLabel(CLOSE_HOUR)}`;
            } else {
                summary = fb.map((b) => timeRange(b)).slice(0, 2).join(', ') + (fb.length > 2 ? ` +${fb.length - 2}` : '');
            }

            const studentBlockedAllDay = student && lastEnd !== null && lastEnd >= CLOSE_HOUR;
            const actionBtn = !f.active
                ? '<button type="button" class="btn btn-sm" disabled>Nonaktif</button>'
                : admin
                    ? `<button type="button" class="btn btn-sm btn-soft" data-view-tl="${f.id}">Lihat timeline</button>`
                    : `<button type="button" class="btn btn-sm btn-soft" data-book-room="${f.id}" ${date < today || studentBlockedAllDay ? 'disabled' : ''}>Pinjam ruang</button>`;

            return `
                <article class="room-card ${f.active ? '' : 'inactive'}${liveC ? ' is-live-card' : ''}">
                    <div class="rc-top">
                        <span class="rc-code">${esc(f.code)}</span>
                        ${badge}
                    </div>
                    <div>
                        <div class="rc-title">${esc(f.name)}</div>
                        <div class="rc-meta">
                            <span>${esc(f.building)}</span>
                            <span>· ${esc(f.type)}</span>
                            <span class="num">· ${f.capacity} orang</span>
                        </div>
                    </div>
                    ${liveStrip}
                    <div class="rc-bar-wrap">
                        <div class="rc-bar" aria-hidden="true">${segs}</div>
                        <div class="rc-bar-scale"><span>06.00</span><span>14.00</span><span>22.00</span></div>
                    </div>
                    <div class="rc-foot">
                        <span class="rc-status-txt num" title="${summary}">${summary}</span>
                        ${actionBtn}
                    </div>
                </article>`;
        };

        const roleSubtitle = admin
            ? 'Pantau pemakaian ruang & jadwal mata kuliah live per hari, atau beralih ke tampilan timeline.'
            : isLecturer()
                ? 'Jadwal kuliah tampil otomatis. Dosen dapat meminjam di jam kosong mana saja (wajib konfirmasi Akademik untuk mata kuliah pengganti).'
                : 'Jadwal kuliah tampil otomatis. Mahasiswa hanya dapat meminjam ruang setelah seluruh mata kuliah di ruang tersebut selesai.';

        page.innerHTML = `
            <div class="page-head">
                <div>
                    <h1>Jadwal &amp; Ketersediaan Ruang</h1>
                    <p>${roleSubtitle}</p>
                </div>
                <div class="page-head-actions">
                    <div class="view-switch" role="tablist" aria-label="Mode tampilan">
                        <button type="button" role="tab" aria-selected="${state.scheduleMode === 'cards'}" class="${state.scheduleMode === 'cards' ? 'on' : ''}" data-mode="cards">${ICON.grid}<span>Kartu Ruang</span></button>
                        <button type="button" role="tab" aria-selected="${state.scheduleMode === 'timeline'}" class="${state.scheduleMode === 'timeline' ? 'on' : ''}" data-mode="timeline">${ICON.timeline}<span>Timeline</span></button>
                    </div>
                    ${admin ? '' : '<button type="button" class="btn btn-primary" id="schedNew">+ Ajukan Peminjaman</button>'}
                </div>
            </div>

            <div class="sched-bar">
                <div class="week">
                    <button type="button" class="icon-btn" id="wkPrev" aria-label="Minggu sebelumnya">${ICON.left}</button>
                    <div class="week-days">
                        ${days.map((ds) => {
                            const d = parseDate(ds);
                            const n = live.filter((b) => b.date === ds).length;
                            const cCount = COURSES.filter((c) => c[1] === d.getDay()).length;
                            const sub = n ? `${n} pinjam` : (cCount ? `${cCount} matkul` : '');
                            return `<button type="button" class="day ${ds === date ? 'on' : ''} ${ds === today ? 'today' : ''} ${ds < today ? 'past' : ''}" data-date="${ds}" aria-label="${dateLong(ds)}">
                                <small>${DAY_SHORT[d.getDay()]}</small>
                                <strong>${d.getDate()}</strong>
                                <em>${sub}</em>
                            </button>`;
                        }).join('')}
                    </div>
                    <button type="button" class="icon-btn" id="wkNext" aria-label="Minggu berikutnya">${ICON.right}</button>
                </div>
                <div class="sched-tools">
                    <span class="muted small month">${weekMonths.join(' – ')}</span>
                    ${date !== today ? '<button type="button" class="btn btn-sm" id="goToday">Hari ini</button>' : ''}
                </div>
            </div>

            <div class="panel">
                <div class="sched-caption">
                    <strong>${dateLong(date)}</strong>
                    <div class="legend">
                        <span><i class="lg-course"></i>Mata kuliah</span>
                        <span><i class="lg-approved"></i>Disetujui</span>
                        <span><i class="lg-pending"></i>Menunggu</span>
                        ${admin ? '' : '<span><i class="lg-mine"></i>Milikmu</span>'}
                        <span><i class="lg-off"></i>Tidak tersedia</span>
                    </div>
                </div>
                <div class="toolbar">
                    <input class="input input-sm search" id="schedQuery" type="search" placeholder="Cari ruang, kode, atau mata kuliah" value="${esc(state.scheduleQuery)}" aria-label="Cari ruang atau mata kuliah">
                    <select class="input input-sm input-auto" id="schedBuilding" aria-label="Filter gedung">
                        <option value="ALL">Semua gedung</option>
                        ${buildings.map((b) => `<option value="${esc(b)}" ${state.scheduleBuilding === b ? 'selected' : ''}>${esc(b)}</option>`).join('')}
                    </select>
                    <select class="input input-sm input-auto" id="schedFloor" aria-label="Filter lantai">
                        <option value="ALL">Semua lantai</option>
                        ${floors.map((fl) => `<option value="${esc(fl)}" ${state.scheduleFloor === fl ? 'selected' : ''}>${esc(fl)}</option>`).join('')}
                    </select>
                    <select class="input input-sm input-auto" id="typeFilter" aria-label="Jenis ruang">
                        <option value="ALL">Semua jenis</option>
                        ${FACILITY_TYPES.map((t) => `<option value="${esc(t)}" ${state.scheduleType === t ? 'selected' : ''}>${esc(t)}</option>`).join('')}
                    </select>
                    <button type="button" class="btn btn-sm btn-ghost" id="schedReset" hidden>Reset</button>
                    <span class="muted small toolbar-count" id="schedCount"></span>
                </div>
                <div id="schedBody"></div>
            </div>`;

        function drawScheduleRows() {
            const body = $('#schedBody', page);
            if (!body) return;
            const qRaw = state.scheduleQuery.trim().toLowerCase();
            const list = state.data.facilities.filter((f) => {
                if (state.scheduleBuilding !== 'ALL' && parseBuildingGroup(f.building) !== state.scheduleBuilding) return false;
                if (state.scheduleFloor !== 'ALL' && parseFloor(f.building) !== state.scheduleFloor) return false;
                if (state.scheduleType !== 'ALL' && f.type !== state.scheduleType) return false;
                if (qRaw) {
                    const roomText = `${f.name} ${f.code} ${f.building} ${f.type}`.toLowerCase();
                    const courseText = coursesForRoomOnDate(f.code, date)
                        .map((c) => `${c.name} ${c.rombel} ${c.dosen}`).join(' ').toLowerCase();
                    if (!roomText.includes(qRaw) && !courseText.includes(qRaw)) return false;
                }
                return true;
            });

            // Urutkan ruang yang sedang LIVE kuliah di paling atas pada tampilan kartu
            if (state.scheduleMode === 'cards' && date === today) {
                list.sort((a, b) => {
                    const la = liveCourseNow(a.code, date) ? 1 : 0;
                    const lb = liveCourseNow(b.code, date) ? 1 : 0;
                    return lb - la;
                });
            }

            const hasFilter = !!(state.scheduleQuery.trim()
                || state.scheduleBuilding !== 'ALL'
                || state.scheduleFloor !== 'ALL'
                || state.scheduleType !== 'ALL');
            $('#schedReset', page).hidden = !hasFilter;
            $('#schedCount', page).textContent = `${list.length} dari ${state.data.facilities.length} ruang`;
            renderSidebarBuildings();

            if (!list.length) {
                body.innerHTML = '<div class="empty"><strong>Tidak ada ruang yang cocok</strong>Ubah kata kunci, gedung, lantai, atau jenis ruang.</div>';
                return;
            }

            if (state.scheduleMode === 'cards') {
                body.innerHTML = `<div class="cards-wrap"><div class="room-grid">${list.map(cardItem).join('')}</div></div>`;
                $$('[data-book-room]', body).forEach((btn) => btn.addEventListener('click', () => {
                    const fid = Number(btn.dataset.bookRoom);
                    const targetDate = date >= today ? date : today;
                    const fac = facilityById(fid);
                    let startPrefill;
                    if (isStudent() && fac) {
                        const le = lastCourseEnd(fac.code, targetDate);
                        if (le !== null) startPrefill = le;
                    }
                    openBookingForm({ facilityId: fid, date: targetDate, start: startPrefill, end: startPrefill != null ? Math.min(startPrefill + 2, CLOSE_HOUR) : undefined });
                }));
                $$('[data-view-tl]', body).forEach((btn) => btn.addEventListener('click', () => {
                    const fac = facilityById(Number(btn.dataset.viewTl));
                    if (fac) state.scheduleQuery = fac.code;
                    state.scheduleMode = 'timeline';
                    renderPage();
                }));
                return;
            }

            body.innerHTML = `
                <div class="tl">
                    <div class="tl-grid">
                        <div class="tl-head">
                            <div class="tl-head-label">Ruang</div>
                            <div class="tl-hours">${Array.from({ length: SPAN }, (_, i) => `<span style="left:${pct(OPEN_HOUR + i)}%">${pad(OPEN_HOUR + i)}</span>`).join('')}</div>
                        </div>
                        ${list.map(row).join('')}
                    </div>
                </div>`;

            $$('.slot', body).forEach((s) => s.addEventListener('click', () => {
                const facilityId = Number(s.dataset.fid);
                const start = Number(s.dataset.hour);
                let end = Math.min(start + 2, CLOSE_HOUR);
                if (conflictsFor({ id: -1, facilityId, date, start, end }).length || courseConflictsFor(facilityId, date, start, end).length) {
                    end = Math.min(start + 1, CLOSE_HOUR);
                }
                if (conflictsFor({ id: -1, facilityId, date, start, end }).length || courseConflictsFor(facilityId, date, start, end).length) {
                    end = Math.min(start + 0.5, CLOSE_HOUR);
                }
                openBookingForm({ facilityId, date, start, end });
            }));

            $$('[data-booking]', body).forEach((b) => b.addEventListener('click', () => openBookingDetail(Number(b.dataset.booking))));
            $$('[data-course]', body).forEach((el) => el.addEventListener('click', () => {
                const fid = Number(el.dataset.fid);
                const fac = facilityById(fid);
                const course = fac ? coursesForRoomOnDate(fac.code, date).find((c) => c.id === el.dataset.course) : null;
                if (course && fac) openCourseDetail(course, fac, date);
            }));
        }

        $$('[data-mode]', page).forEach((btn) => btn.addEventListener('click', () => {
            if (state.scheduleMode === btn.dataset.mode) return;
            state.scheduleMode = btn.dataset.mode;
            $$('[data-mode]', page).forEach((b) => {
                const on = b.dataset.mode === state.scheduleMode;
                b.classList.toggle('on', on);
                b.setAttribute('aria-selected', String(on));
            });
            drawScheduleRows();
        }));

        $$('.day', page).forEach((b) => b.addEventListener('click', () => { state.scheduleDate = b.dataset.date; renderPage(); }));
        $('#wkPrev').addEventListener('click', () => { state.scheduleDate = isoDate(addDays(base, -7)); renderPage(); });
        $('#wkNext').addEventListener('click', () => { state.scheduleDate = isoDate(addDays(base, 7)); renderPage(); });
        const goToday = $('#goToday');
        if (goToday) goToday.addEventListener('click', () => { state.scheduleDate = today; renderPage(); });

        $('#schedQuery').addEventListener('input', (e) => { state.scheduleQuery = e.target.value; drawScheduleRows(); });
        $('#schedBuilding').addEventListener('change', (e) => {
            state.scheduleBuilding = e.target.value;
            const validFloors = floorOptions(state.scheduleBuilding);
            if (state.scheduleFloor !== 'ALL' && !validFloors.includes(state.scheduleFloor)) {
                state.scheduleFloor = 'ALL';
            }
            const floorEl = $('#schedFloor');
            floorEl.innerHTML = `<option value="ALL">Semua lantai</option>${validFloors.map((fl) => `<option value="${esc(fl)}" ${state.scheduleFloor === fl ? 'selected' : ''}>${esc(fl)}</option>`).join('')}`;
            drawScheduleRows();
        });
        $('#schedFloor').addEventListener('change', (e) => { state.scheduleFloor = e.target.value; drawScheduleRows(); });
        $('#typeFilter').addEventListener('change', (e) => { state.scheduleType = e.target.value; drawScheduleRows(); });
        $('#schedReset').addEventListener('click', () => {
            state.scheduleQuery = '';
            state.scheduleBuilding = 'ALL';
            state.scheduleFloor = 'ALL';
            state.scheduleType = 'ALL';
            renderPage();
        });

        const newBtn = $('#schedNew');
        if (newBtn) newBtn.addEventListener('click', () => openBookingForm({ date: date >= today ? date : today }));

        drawScheduleRows();
    }

    // ---------------------------------------------------------
    // Detail jadwal mata kuliah (read-only)
    // ---------------------------------------------------------
    function openCourseDetail(c, f, dateStr) {
        const isLiveNow = dateStr === todayISO() && (() => {
            const n = new Date();
            const h = n.getHours() + n.getMinutes() / 60;
            return h >= c.start && h < c.end;
        })();
        const lastEnd = lastCourseEnd(f.code, dateStr);
        const ruleNote = isStudent()
            ? `<div class="note note-warn"><strong>Aturan peminjaman Mahasiswa</strong><p>Mahasiswa hanya dapat mengajukan peminjaman di ruang ini setelah seluruh mata kuliah hari itu selesai (${lastEnd >= CLOSE_HOUR ? 'jadwal kuliah penuh hingga malam' : `mulai ${hourLabel(lastEnd)}`}).</p></div>`
            : isLecturer()
                ? `<div class="note note-ok"><strong>Aturan peminjaman Dosen</strong><p>Dosen dapat mengajukan peminjaman pada jam kosong mana saja di luar jadwal kuliah. Jika untuk mata kuliah pengganti, wajib konfirmasi ke Bagian Akademik.</p></div>`
                : '';

        openDrawer({
            title: esc(c.name),
            subtitle: `Jadwal Mata Kuliah Sirama · ${dateLong(dateStr)}`,
            body: `
                <div class="detail-top">
                    ${isLiveNow ? '<span class="rc-badge rc-live"><i></i>LIVE · Sedang berlangsung</span>' : '<span class="rc-badge rc-course">Jadwal Kuliah Tetap</span>'}
                </div>
                ${ruleNote}
                <dl class="dl">
                    <dt>Ruang</dt><dd>${esc(f.name)}<small>${esc(f.code)} · ${esc(f.building)}</small></dd>
                    <dt>Mata kuliah</dt><dd>${esc(c.name)}</dd>
                    <dt>Kelas / Rombel</dt><dd>${esc(c.rombel)}</dd>
                    <dt>Kode dosen</dt><dd>${esc(c.dosen)}</dd>
                    <dt>Waktu</dt><dd class="num">${hourLabel(c.start)}–${hourLabel(c.end)} <span class="muted">(${formatDur(c.end - c.start)})</span></dd>
                </dl>`,
            footer: '<button type="button" class="btn" data-close>Tutup</button>'
        });
    }

    // ---------------------------------------------------------
    // Form pengajuan (mahasiswa & dosen)
    // ---------------------------------------------------------
    function openBookingForm(prefill = {}) {
        const active = state.data.facilities.filter((f) => f.active);
        if (!active.length) {
            toast('Belum ada ruang yang bisa dipinjam.');
            return;
        }

        const lecturer = isLecturer();
        const student = isStudent();
        const today = todayISO();
        const now = new Date();
        const nowH = now.getHours() + now.getMinutes() / 60;
        let date = prefill.date && prefill.date >= today ? prefill.date : today;
        const facilityId = prefill.facilityId && active.some((f) => f.id === prefill.facilityId) ? prefill.facilityId : active[0].id;
        const initFac = facilityById(facilityId);

        let start = prefill.start;
        let end = prefill.end;

        if (start == null) {
            const nextHalf = Math.ceil(nowH * 2) / 2;
            start = date === today ? Math.max(OPEN_HOUR, nextHalf) : 8;
            if (student && initFac) {
                const le = lastCourseEnd(initFac.code, date);
                if (le !== null && start < le) start = le;
            }
            if (start > CLOSE_HOUR - 0.5) {
                date = isoDate(addDays(now, 1));
                start = 8;
                if (student && initFac) {
                    const leNext = lastCourseEnd(initFac.code, date);
                    if (leNext !== null && start < leNext) start = leNext;
                }
            }
            end = Math.min(start + 2, CLOSE_HOUR);
        }

        const hourOptions = (from, to, selected) => {
            let html = '';
            for (let h = from; h <= to + 1e-6; h += 0.5) {
                const val = Math.round(h * 2) / 2;
                html += `<option value="${val}" ${Math.abs(val - selected) < 0.01 ? 'selected' : ''}>${hourLabel(val)}</option>`;
            }
            return html;
        };
        const facilityOptions = FACILITY_TYPES
            .map((t) => {
                const list = active.filter((f) => f.type === t);
                if (!list.length) return '';
                return `<optgroup label="${t}">${list.map((f) => `<option value="${f.id}" ${f.id === facilityId ? 'selected' : ''}>${esc(f.name)}</option>`).join('')}</optgroup>`;
            })
            .join('');

        const lecturerFields = lecturer ? `
            <div class="field">
                <label for="bkCategory">Jenis peminjaman (Dosen)</label>
                <select id="bkCategory" class="input">
                    <option value="REGULAR">Kegiatan Umum / Bimbingan / Rapat</option>
                    <option value="MAKEUP">Mata Kuliah Pengganti</option>
                </select>
            </div>
            <div class="note note-warn" id="bkAcademicBox" hidden>
                <strong>Wajib konfirmasi ke Bagian Akademik</strong>
                <p style="margin-bottom:8px">Peminjaman ruang oleh dosen untuk mata kuliah pengganti harus dikonfirmasi ke Bagian Akademik terlebih dahulu.</p>
                <label class="check">
                    <input type="checkbox" id="bkAcademicConfirm">
                    <span>Saya telah / akan mengonfirmasi jadwal ini ke Bagian Akademik</span>
                </label>
            </div>` : '';

        openDrawer({
            title: 'Ajukan peminjaman',
            subtitle: lecturer
                ? 'Dosen dapat memilih jam kosong mana saja. Mata kuliah pengganti wajib konfirmasi Akademik.'
                : 'Mahasiswa hanya dapat meminjam ruang setelah seluruh mata kuliah di ruang tersebut selesai.',
            body: `
                <form id="bkForm" novalidate>
                    <div class="field">
                        <label for="bkFac">Ruang</label>
                        <select id="bkFac" class="input">${facilityOptions}</select>
                        <small class="field-hint" id="bkFacInfo"></small>
                    </div>
                    <div class="field">
                        <label for="bkDate">Tanggal</label>
                        <input id="bkDate" type="date" class="input" min="${today}" value="${date}">
                    </div>
                    <div class="row2">
                        <div class="field">
                            <label for="bkStart">Mulai</label>
                            <select id="bkStart" class="input">${hourOptions(OPEN_HOUR, CLOSE_HOUR - 0.5, start)}</select>
                        </div>
                        <div class="field">
                            <label for="bkEnd">Selesai</label>
                            <select id="bkEnd" class="input">${hourOptions(OPEN_HOUR + 0.5, CLOSE_HOUR, end)}</select>
                        </div>
                    </div>
                    <div id="bkCheck" aria-live="polite"></div>
                    ${lecturerFields}
                    <div class="field">
                        <label for="bkPeople">Jumlah peserta</label>
                        <input id="bkPeople" type="number" class="input" min="1" inputmode="numeric" placeholder="cth. 8">
                        <small class="field-err" id="bkPeopleErr"></small>
                    </div>
                    <div class="field">
                        <label for="bkPurpose">Keperluan</label>
                        <textarea id="bkPurpose" class="input" rows="3" maxlength="200" placeholder="${lecturer ? 'cth. Mata kuliah pengganti PBO kelas IF-05-01' : 'cth. Rapat kelompok tugas besar PBO'}"></textarea>
                        <div class="field-foot">
                            <small class="field-err" id="bkPurposeErr"></small>
                            <small class="field-hint" id="bkCount">0/200</small>
                        </div>
                    </div>
                </form>`,
            footer: `
                <button type="button" class="btn" data-close>Batal</button>
                <button type="submit" form="bkForm" class="btn btn-primary" id="bkSubmit">Kirim pengajuan</button>`
        });

        const els = {
            fac: $('#bkFac'), date: $('#bkDate'), start: $('#bkStart'), end: $('#bkEnd'),
            people: $('#bkPeople'), purpose: $('#bkPurpose')
        };
        const catEl = $('#bkCategory');
        const acadBox = $('#bkAcademicBox');
        const acadChk = $('#bkAcademicConfirm');
        const myEmail = me().email;
        let attempted = false;

        const read = () => ({
            facilityId: Number(els.fac.value),
            date: els.date.value,
            start: Number(els.start.value),
            end: Number(els.end.value),
            people: parseInt(els.people.value, 10) || 0,
            purpose: els.purpose.value.trim(),
            isMakeupClass: lecturer && catEl ? catEl.value === 'MAKEUP' : false,
            academicConfirmed: lecturer && acadChk ? acadChk.checked : false
        });

        function slotIssues(v, f) {
            const issues = [];
            const t = todayISO();
            const curNow = new Date();
            const curH = curNow.getHours() + curNow.getMinutes() / 60;
            if (!v.date) issues.push('Pilih tanggal peminjaman.');
            else if (v.date < t) issues.push('Tanggal yang dipilih sudah lewat.');
            else if (v.date === t && v.start <= curH) issues.push('Jam mulai sudah lewat untuk hari ini.');
            if (v.end <= v.start) issues.push('Jam selesai harus setelah jam mulai.');
            else if (v.end - v.start > MAX_HOURS) issues.push(`Durasi maksimal ${MAX_HOURS} jam untuk satu pengajuan.`);

            if (student && f && v.date) {
                const le = lastCourseEnd(f.code, v.date);
                if (le !== null && v.start < le) {
                    issues.push(le >= CLOSE_HOUR
                        ? 'Ruang ini terpakai jadwal mata kuliah hingga malam hari.'
                        : `Peminjaman mahasiswa hanya diizinkan setelah seluruh mata kuliah di ruang ini selesai (mulai ${hourLabel(le)}).`);
                }
            }
            if (v.isMakeupClass && !v.academicConfirmed) {
                issues.push('Centang konfirmasi ke Bagian Akademik untuk pengajuan mata kuliah pengganti.');
            }
            return issues;
        }

        function validateFields(v, f) {
            let peopleErr = '';
            if (!v.people || v.people < 1) peopleErr = 'Isi jumlah peserta.';
            else if (v.people > f.capacity) peopleErr = `Melebihi kapasitas ruang (${f.capacity} orang).`;
            $('#bkPeopleErr').textContent = peopleErr;
            els.people.classList.toggle('invalid', !!peopleErr);

            const purposeErr = v.purpose.length < 10 ? 'Jelaskan keperluan minimal 10 karakter.' : '';
            $('#bkPurposeErr').textContent = purposeErr;
            els.purpose.classList.toggle('invalid', !!purposeErr);

            return !peopleErr && !purposeErr;
        }

        function check() {
            const v = read();
            const f = facilityById(v.facilityId);
            const roomCourses = v.date ? coursesForRoomOnDate(f.code, v.date) : [];
            const le = roomCourses.length ? Math.max(...roomCourses.map((c) => c.end)) : null;
            const courseHint = roomCourses.length
                ? ` · ${roomCourses.length} matkul hari ini (selesai ${hourLabel(le)})`
                : ' · tidak ada matkul hari ini';
            $('#bkFacInfo').textContent = `${f.building} · kapasitas ${f.capacity} orang${courseHint}`;
            $('#bkCount').textContent = `${els.purpose.value.length}/200`;

            if (acadBox) acadBox.hidden = !v.isMakeupClass;

            const issues = slotIssues(v, f);
            const courseClash = v.date && v.end > v.start ? courseConflictsFor(v.facilityId, v.date, v.start, v.end) : [];
            const conflicts = v.date && v.end > v.start ? conflictsFor({ id: -1, ...v }) : [];

            let html;
            if (courseClash.length) {
                html = `<div class="note note-bad"><strong>Bentrok dengan jadwal mata kuliah</strong><ul>${courseClash
                    .map((c) => `<li>${hourLabel(c.start)}–${hourLabel(c.end)} · ${esc(c.name)} (${esc(c.rombel)}, ${esc(c.dosen)})</li>`)
                    .join('')}</ul></div>`;
            } else if (conflicts.length) {
                html = `<div class="note note-bad"><strong>Jam ini sudah terisi</strong><ul>${conflicts
                    .sort((a, b) => a.start - b.start)
                    .map((c) => `<li>${timeRange(c)} · ${c.status === 'APPROVED' ? 'sudah disetujui' : 'sedang diajukan'}${c.email === myEmail ? ' (pengajuanmu)' : ''}</li>`)
                    .join('')}</ul></div>`;
            } else if (issues.length) {
                html = `<div class="note note-warn">${issues.map(esc).join('<br>')}</div>`;
            } else {
                const extra = v.isMakeupClass ? ' · Mata Kuliah Pengganti (Konfirmasi Akademik)' : '';
                html = `<div class="note note-ok">Tersedia · ${dateShort(v.date)}, ${hourLabel(v.start)}–${hourLabel(v.end)} (${formatDur(v.end - v.start)})${extra}</div>`;
            }
            $('#bkCheck').innerHTML = html;
            $('#bkSubmit').disabled = courseClash.length > 0 || conflicts.length > 0 || issues.length > 0;

            if (attempted) validateFields(v, f);
        }

        Object.values(els).forEach((el) => {
            el.addEventListener('input', check);
            el.addEventListener('change', check);
        });
        if (catEl) catEl.addEventListener('change', check);
        if (acadChk) acadChk.addEventListener('change', check);
        els.start.addEventListener('change', () => {
            if (Number(els.end.value) <= Number(els.start.value)) {
                els.end.value = String(Math.min(Number(els.start.value) + 1, CLOSE_HOUR));
            }
            check();
        });
        check();

        $('#bkForm').addEventListener('submit', (e) => {
            e.preventDefault();
            attempted = true;
            check();
            if ($('#bkSubmit').disabled) return;

            const v = read();
            const f = facilityById(v.facilityId);
            if (!validateFields(v, f)) {
                const firstInvalid = $('#bkForm .invalid');
                if (firstInvalid) firstInvalid.focus();
                return;
            }

            const u = me();
            const id = nextId(state.data.bookings, 1000);
            const at = Date.now();
            const logText = v.isMakeupClass
                ? 'Pengajuan dibuat (Mata Kuliah Pengganti · wajib konfirmasi Bagian Akademik)'
                : 'Pengajuan dibuat';
            const newBooking = {
                id, facilityId: v.facilityId, date: v.date, start: v.start, end: v.end,
                status: 'PENDING', email: u.email, name: u.name, role: u.role,
                isMakeupClass: v.isMakeupClass, academicConfirmed: v.academicConfirmed,
                purpose: v.purpose, people: v.people,
                createdAt: at, reason: '', log: [{ at, text: logText }]
            };
            state.data.bookings.push(newBooking);
            saveData();
            persistBookingCreateApi(newBooking);
            closeDrawer();
            state.scheduleDate = v.date;
            renderPage();
            toast(v.isMakeupClass
                ? `Pengajuan #${id} terkirim (pastikan sudah konfirmasi ke Bagian Akademik).`
                : `Pengajuan #${id} terkirim, menunggu persetujuan admin.`);
        });
    }

    // ---------------------------------------------------------
    // Detail pengajuan
    // ---------------------------------------------------------
    function openBookingDetail(id) {
        const b = bookingById(id);
        if (!b) return;
        const admin = isAdmin();
        const mine = b.email === me().email;
        if (!admin && !mine) return;

        const f = facilityById(b.facilityId);
        const pending = b.status === 'PENDING';
        const approvedClash = pending ? conflictsFor(b, ['APPROVED']) : [];
        const pendingClash = pending ? conflictsFor(b, ['PENDING']) : [];

        let notes = '';
        if (b.isMakeupClass) {
            notes += '<div class="note note-warn"><strong>Mata Kuliah Pengganti · Konfirmasi Akademik</strong><p>Pengajuan ini ditandai sebagai mata kuliah pengganti dan memerlukan konfirmasi ke Bagian Akademik.</p></div>';
        }
        if (b.status === 'REJECTED' && b.reason) {
            notes += `<div class="note note-bad"><strong>Alasan penolakan</strong><p>${esc(b.reason)}</p></div>`;
        }
        if (admin && approvedClash.length) {
            notes += `<div class="note note-bad"><strong>Tidak bisa disetujui</strong><p>Jam ini sudah dipakai pengajuan yang disetujui: ${approvedClash.map((c) => `#${c.id} (${timeRange(c)})`).join(', ')}.</p></div>`;
        } else if (admin && pendingClash.length) {
            notes += `<div class="note note-warn"><strong>Ada pengajuan lain di jam yang sama</strong><p>${pendingClash.map((c) => `#${c.id} ${esc(c.name)} (${timeRange(c)})`).join(', ')}. Jika yang ini disetujui, pengajuan tersebut tidak bisa disetujui lagi.</p></div>`;
        }
        if (admin && pending && b.people > f.capacity) {
            notes += `<div class="note note-warn">Jumlah peserta (${b.people}) melebihi kapasitas ruang (${f.capacity}).</div>`;
        }

        let footer = '';
        if (admin && pending) {
            footer = `
                <button type="button" class="btn btn-danger-outline" id="dReject">Tolak</button>
                <span class="spacer"></span>
                <button type="button" class="btn" data-close>Tutup</button>
                <button type="button" class="btn btn-primary" id="dApprove" ${approvedClash.length ? 'disabled' : ''}>Setujui</button>`;
        } else if (mine && pending) {
            footer = `
                <button type="button" class="btn btn-danger-outline" id="dCancel">Batalkan pengajuan</button>
                <span class="spacer"></span>
                <button type="button" class="btn" data-close>Tutup</button>`;
        } else {
            footer = '<button type="button" class="btn" data-close>Tutup</button>';
        }

        openDrawer({
            title: `Pengajuan #${b.id}`,
            subtitle: `Dikirim ${relTime(b.createdAt)}`,
            body: `
                <div class="detail-top">${statusTag(b.status)}</div>
                ${notes}
                <dl class="dl">
                    <dt>Ruang</dt><dd>${esc(f.name)}<small>${esc(f.code)} · ${esc(f.building)}</small></dd>
                    <dt>Tanggal</dt><dd>${dateLong(b.date)}</dd>
                    <dt>Jam</dt><dd class="num">${timeRange(b)} <span class="muted">(${formatDur(b.end - b.start)})</span></dd>
                    <dt>Peserta</dt><dd class="num">${b.people} orang <span class="muted">· kapasitas ${f.capacity}</span></dd>
                    <dt>Keperluan</dt><dd>${esc(b.purpose)}</dd>
                    ${admin ? `<dt>Pemohon</dt><dd>${esc(b.name)}<small>${esc(b.email)}</small></dd>` : ''}
                </dl>
                <h3 class="sub">Riwayat</h3>
                <ol class="history">
                    ${b.log.map((l) => `<li><span>${esc(l.text)}</span><time>${stamp(l.at)}</time></li>`).join('')}
                </ol>`,
            footer
        });

        const approveBtn = $('#dApprove', layer);
        if (approveBtn) approveBtn.addEventListener('click', () => { if (approveBooking(b.id)) { closeDrawer(); renderPage(); } });
        const rejectBtn = $('#dReject', layer);
        if (rejectBtn) rejectBtn.addEventListener('click', async () => { if (await rejectBooking(b.id)) { closeDrawer(); renderPage(); } });
        const cancelBtn = $('#dCancel', layer);
        if (cancelBtn) cancelBtn.addEventListener('click', async () => { if (await cancelBooking(b.id)) { closeDrawer(); renderPage(); } });
    }

    // ---------------------------------------------------------
    // Aksi pengajuan (dijaga sesuai peran)
    // ---------------------------------------------------------
    function approveBooking(id) {
        if (!isAdmin()) { toast('Hanya admin yang dapat menyetujui pengajuan.'); return false; }
        const b = bookingById(id);
        if (!b || b.status !== 'PENDING') return false;
        if (conflictsFor(b, ['APPROVED']).length) {
            toast('Tidak bisa disetujui: jam tersebut sudah terpakai.');
            return false;
        }
        b.status = 'APPROVED';
        b.log.push({ at: Date.now(), text: `Disetujui oleh ${me().name}` });
        saveData();
        persistBookingStatusApi(b.id, 'APPROVED');
        toast(`Pengajuan #${id} disetujui.`);
        return true;
    }

    async function rejectBooking(id) {
        if (!isAdmin()) { toast('Hanya admin yang dapat menolak pengajuan.'); return false; }
        const b = bookingById(id);
        if (!b || b.status !== 'PENDING') return false;
        const reason = await rejectDialog(b);
        if (!reason) return false;
        b.status = 'REJECTED';
        b.reason = reason;
        b.log.push({ at: Date.now(), text: `Ditolak oleh ${me().name}` });
        saveData();
        persistBookingStatusApi(b.id, 'REJECTED', reason);
        toast(`Pengajuan #${id} ditolak.`);
        return true;
    }

    async function cancelBooking(id) {
        const b = bookingById(id);
        if (!b || b.status !== 'PENDING' || b.email !== me().email) return false;
        const f = facilityById(b.facilityId);
        const ok = await confirmDialog({
            title: 'Batalkan pengajuan?',
            message: `Pengajuan #${b.id} untuk <strong>${esc(f.name)}</strong> pada ${dateShort(b.date)}, ${timeRange(b)} akan dibatalkan. Tindakan ini tidak bisa diurungkan.`,
            confirmText: 'Ya, batalkan',
            danger: true
        });
        if (!ok) return false;
        b.status = 'CANCELLED';
        b.log.push({ at: Date.now(), text: 'Dibatalkan oleh pemohon' });
        saveData();
        persistBookingStatusApi(b.id, 'CANCELLED');
        toast(`Pengajuan #${id} dibatalkan.`);
        return true;
    }

    // ---------------------------------------------------------
    // Pengajuan saya (mahasiswa)
    // ---------------------------------------------------------
    function renderRequests(page) {
        const myEmail = me().email;
        const today = todayISO();
        const nowHour = new Date().getHours();
        const mine = state.data.bookings.filter((b) => b.email === myEmail).sort((a, b) => b.createdAt - a.createdAt);
        const filters = ['ALL', 'PENDING', 'APPROVED', 'REJECTED', 'CANCELLED'];
        const counts = Object.fromEntries(filters.map((k) => [k, k === 'ALL' ? mine.length : mine.filter((b) => b.status === k).length]));
        const list = state.requestFilter === 'ALL' ? mine : mine.filter((b) => b.status === state.requestFilter);

        const next = mine
            .filter((b) => b.status === 'APPROVED' && (b.date > today || (b.date === today && b.end > nowHour)))
            .sort((a, b) => a.date.localeCompare(b.date) || a.start - b.start)[0];

        const emptyText = {
            ALL: ['Belum ada pengajuan', 'Pengajuan peminjaman yang kamu kirim akan muncul di sini.'],
            PENDING: ['Tidak ada yang menunggu', 'Semua pengajuanmu sudah diputuskan admin.'],
            APPROVED: ['Belum ada yang disetujui', 'Pengajuan yang disetujui admin akan tampil di sini.'],
            REJECTED: ['Tidak ada yang ditolak', 'Bagus, belum ada pengajuan yang ditolak.'],
            CANCELLED: ['Tidak ada yang dibatalkan', 'Pengajuan yang kamu batalkan akan tampil di sini.']
        }[state.requestFilter];

        page.innerHTML = `
            <div class="page-head">
                <div>
                    <h1>Pengajuan saya</h1>
                    <p>Pantau status setiap pengajuan peminjaman yang kamu kirim.</p>
                </div>
                <button type="button" class="btn btn-primary" id="reqNew">Ajukan peminjaman</button>
            </div>

            ${next ? `
                <div class="upnext">
                    <span class="upnext-label">Jadwal terdekat</span>
                    <strong>${esc(facilityById(next.facilityId).name)}</strong>
                    <span class="num">${dateFriendly(next.date)}, ${timeRange(next)}</span>
                    <button type="button" class="btn btn-sm" data-open="${next.id}">Lihat detail</button>
                </div>` : ''}

            <div class="segmented" role="tablist" aria-label="Filter status">
                ${filters.map((k) => `
                    <button type="button" role="tab" aria-selected="${state.requestFilter === k}" class="${state.requestFilter === k ? 'on' : ''}" data-filter="${k}">
                        ${k === 'ALL' ? 'Semua' : STATUS_LABEL[k]}<span>${counts[k]}</span>
                    </button>`).join('')}
            </div>

            <div class="panel">
                ${list.length ? `
                    <table class="table table-click">
                        <thead>
                            <tr>
                                <th>Ruang</th>
                                <th>Waktu</th>
                                <th class="hide-sm">Keperluan</th>
                                <th>Status</th>
                                <th class="cell-arrow"></th>
                            </tr>
                        </thead>
                        <tbody>
                            ${list.map((b) => {
                                const f = facilityById(b.facilityId);
                                return `
                                    <tr data-open="${b.id}" tabindex="0">
                                        <td><div class="cell-main">${esc(f.name)}</div><div class="cell-sub">#${b.id} · ${esc(f.code)}</div></td>
                                        <td><div class="cell-main num">${dateFriendly(b.date)}</div><div class="cell-sub num">${timeRange(b)}</div></td>
                                        <td class="cell-purpose hide-sm">${esc(b.purpose)}${b.isMakeupClass ? '<div class="cell-sub warn-text">Mata Kuliah Pengganti · Konfirmasi Akademik</div>' : ''}${b.status === 'REJECTED' && b.reason ? `<div class="cell-sub bad-text">${esc(b.reason)}</div>` : ''}</td>
                                        <td>${statusTag(b.status)}</td>
                                        <td class="cell-arrow">${ICON.right}</td>
                                    </tr>`;
                            }).join('')}
                        </tbody>
                    </table>` : `
                    <div class="empty">
                        <strong>${emptyText[0]}</strong>${emptyText[1]}
                        ${state.requestFilter === 'ALL' ? '<div><button type="button" class="btn" id="reqEmptyNew">Ajukan peminjaman pertama</button></div>' : ''}
                    </div>`}
            </div>`;

        $('#reqNew').addEventListener('click', () => openBookingForm());
        const emptyNew = $('#reqEmptyNew');
        if (emptyNew) emptyNew.addEventListener('click', () => openBookingForm());

        $$('[data-filter]', page).forEach((b) => b.addEventListener('click', () => { state.requestFilter = b.dataset.filter; renderPage(); }));
        $$('[data-open]', page).forEach((el) => {
            el.addEventListener('click', () => openBookingDetail(Number(el.dataset.open)));
            if (el.tagName === 'TR') {
                el.addEventListener('keydown', (e) => { if (e.key === 'Enter') openBookingDetail(Number(el.dataset.open)); });
            }
        });
    }

    // ---------------------------------------------------------
    // Antrean persetujuan (admin)
    // ---------------------------------------------------------
    function renderQueue(page) {
        const pending = state.data.bookings
            .filter((b) => b.status === 'PENDING')
            .sort((a, b) => a.date.localeCompare(b.date) || a.start - b.start);

        const decided = state.data.bookings
            .filter((b) => (b.status === 'APPROVED' || b.status === 'REJECTED') && b.log.length > 1)
            .sort((a, b) => b.log[b.log.length - 1].at - a.log[a.log.length - 1].at)
            .slice(0, 6);

        const item = (b) => {
            const f = facilityById(b.facilityId);
            const d = parseDate(b.date);
            const approvedClash = conflictsFor(b, ['APPROVED']);
            const pendingClash = conflictsFor(b, ['PENDING']);
            let flag = '';
            if (b.isMakeupClass) flag += '<span class="q-flag warn">Mata Kuliah Pengganti · Konfirmasi Akademik</span> ';
            if (approvedClash.length) flag += `<span class="q-flag">Bentrok dengan jadwal disetujui #${approvedClash[0].id}</span>`;
            else if (pendingClash.length) flag += `<span class="q-flag warn">Jam sama dengan pengajuan ${pendingClash.map((c) => `#${c.id}`).join(', ')}</span>`;

            return `
                <article class="queue-item" data-open="${b.id}" tabindex="0">
                    <div class="q-date"><span>${DAY_SHORT[d.getDay()]}</span><strong>${d.getDate()}</strong><span>${MON_SHORT[d.getMonth()]}</span></div>
                    <div>
                        <div class="q-title">${esc(f.name)} <span class="muted num">· ${timeRange(b)}</span></div>
                        <div class="q-purpose">${esc(b.purpose)}</div>
                        <div class="q-meta">
                            ${esc(b.name)} · <span class="${b.people > f.capacity ? 'warn-text' : ''}">${b.people} orang${b.people > f.capacity ? ` (kapasitas ${f.capacity})` : ''}</span> · dikirim ${relTime(b.createdAt)}
                        </div>
                        ${flag}
                    </div>
                    <div class="q-actions">
                        <button type="button" class="btn btn-sm btn-danger-outline" data-reject="${b.id}">Tolak</button>
                        <button type="button" class="btn btn-sm btn-primary" data-approve="${b.id}" ${approvedClash.length ? 'disabled title="Jam sudah terpakai"' : ''}>Setujui</button>
                    </div>
                </article>`;
        };

        page.innerHTML = `
            <div class="page-head">
                <div>
                    <h1>Antrean persetujuan</h1>
                    <p>${pending.length ? `${pending.length} pengajuan menunggu keputusan, diurutkan dari jadwal terdekat.` : 'Tidak ada pengajuan yang menunggu keputusan.'}</p>
                </div>
            </div>

            <div class="panel">
                ${pending.length ? pending.map(item).join('') : '<div class="empty"><strong>Antrean kosong</strong>Pengajuan baru dari mahasiswa akan muncul di sini.</div>'}
            </div>

            ${decided.length ? `
                <div class="panel">
                    <div class="panel-head"><h2>Keputusan terakhir</h2></div>
                    <table class="table table-click">
                        <thead><tr><th>Ruang</th><th>Waktu</th><th class="hide-sm">Pemohon</th><th>Status</th><th class="hide-sm">Diputuskan</th></tr></thead>
                        <tbody>
                            ${decided.map((b) => `
                                <tr data-open="${b.id}" tabindex="0">
                                    <td><div class="cell-main">${esc(facilityById(b.facilityId).name)}</div><div class="cell-sub">#${b.id}</div></td>
                                    <td><div class="cell-main num">${dateFriendly(b.date)}</div><div class="cell-sub num">${timeRange(b)}</div></td>
                                    <td class="hide-sm">${esc(b.name)}</td>
                                    <td>${statusTag(b.status)}</td>
                                    <td class="hide-sm muted">${relTime(b.log[b.log.length - 1].at)}</td>
                                </tr>`).join('')}
                        </tbody>
                    </table>
                </div>` : ''}`;

        $$('[data-open]', page).forEach((el) => {
            el.addEventListener('click', (e) => {
                if (e.target.closest('button')) return;
                openBookingDetail(Number(el.dataset.open));
            });
            el.addEventListener('keydown', (e) => {
                if (e.key === 'Enter' && e.target === el) openBookingDetail(Number(el.dataset.open));
            });
        });
        $$('[data-approve]', page).forEach((btn) => btn.addEventListener('click', () => {
            if (approveBooking(Number(btn.dataset.approve))) renderPage();
        }));
        $$('[data-reject]', page).forEach((btn) => btn.addEventListener('click', async () => {
            if (await rejectBooking(Number(btn.dataset.reject))) renderPage();
        }));
    }

    // ---------------------------------------------------------
    // Kelola fasilitas (admin)
    // ---------------------------------------------------------
    function renderFacilities(page) {
        const buildings = buildingOptions();
        const floors = floorOptions(state.facilityBuilding);
        if (state.facilityFloor !== 'ALL' && !floors.includes(state.facilityFloor)) {
            state.facilityFloor = 'ALL';
        }

        page.innerHTML = `
            <div class="page-head">
                <div>
                    <h1>Fasilitas</h1>
                    <p>Ruang yang bisa dipinjam mahasiswa. Nonaktifkan ruang yang sedang diperbaiki.</p>
                </div>
                <button type="button" class="btn btn-primary" id="facNew">Tambah ruang</button>
            </div>
            <div class="panel">
                <div class="toolbar">
                    <input class="input input-sm search" id="facQuery" type="search" placeholder="Cari nama, kode, atau gedung" value="${esc(state.facilityQuery)}" aria-label="Cari ruang">
                    <select class="input input-sm input-auto" id="facBuilding" aria-label="Filter gedung">
                        <option value="ALL">Semua gedung</option>
                        ${buildings.map((b) => `<option value="${esc(b)}" ${state.facilityBuilding === b ? 'selected' : ''}>${esc(b)}</option>`).join('')}
                    </select>
                    <select class="input input-sm input-auto" id="facFloor" aria-label="Filter lantai">
                        <option value="ALL">Semua lantai</option>
                        ${floors.map((fl) => `<option value="${esc(fl)}" ${state.facilityFloor === fl ? 'selected' : ''}>${esc(fl)}</option>`).join('')}
                    </select>
                    <select class="input input-sm input-auto" id="facType" aria-label="Jenis ruang">
                        <option value="ALL">Semua jenis</option>
                        ${FACILITY_TYPES.map((t) => `<option value="${esc(t)}" ${state.facilityType === t ? 'selected' : ''}>${esc(t)}</option>`).join('')}
                    </select>
                    <button type="button" class="btn btn-sm btn-ghost" id="facReset" hidden>Reset</button>
                    <span class="muted small toolbar-count" id="facCount"></span>
                </div>
                <div id="facTable"></div>
            </div>`;

        $('#facNew').addEventListener('click', () => openFacilityForm(null));
        $('#facQuery').addEventListener('input', (e) => { state.facilityQuery = e.target.value; drawFacilityTable(); });
        $('#facBuilding').addEventListener('change', (e) => {
            state.facilityBuilding = e.target.value;
            const validFloors = floorOptions(state.facilityBuilding);
            if (state.facilityFloor !== 'ALL' && !validFloors.includes(state.facilityFloor)) {
                state.facilityFloor = 'ALL';
            }
            const floorEl = $('#facFloor');
            floorEl.innerHTML = `<option value="ALL">Semua lantai</option>${validFloors.map((fl) => `<option value="${esc(fl)}" ${state.facilityFloor === fl ? 'selected' : ''}>${esc(fl)}</option>`).join('')}`;
            drawFacilityTable();
        });
        $('#facFloor').addEventListener('change', (e) => { state.facilityFloor = e.target.value; drawFacilityTable(); });
        $('#facType').addEventListener('change', (e) => { state.facilityType = e.target.value; drawFacilityTable(); });
        $('#facReset').addEventListener('click', () => {
            state.facilityQuery = '';
            state.facilityBuilding = 'ALL';
            state.facilityFloor = 'ALL';
            state.facilityType = 'ALL';
            renderPage();
        });
        drawFacilityTable();
    }

    function drawFacilityTable() {
        const box = $('#facTable');
        if (!box) return;
        const today = todayISO();
        const weekEnd = isoDate(addDays(new Date(), 6));
        const list = state.data.facilities.filter((f) => matchesFacilityFilter(f, {
            query: state.facilityQuery,
            building: state.facilityBuilding,
            floor: state.facilityFloor,
            type: state.facilityType
        }));

        const hasFilter = !!(state.facilityQuery.trim()
            || state.facilityBuilding !== 'ALL'
            || state.facilityFloor !== 'ALL'
            || state.facilityType !== 'ALL');
        const resetBtn = $('#facReset');
        if (resetBtn) resetBtn.hidden = !hasFilter;

        $('#facCount').textContent = `${list.length} dari ${state.data.facilities.length} ruang`;

        if (!list.length) {
            box.innerHTML = '<div class="empty"><strong>Tidak ditemukan</strong>Coba kata kunci atau jenis ruang lain.</div>';
            return;
        }

        box.innerHTML = `
            <table class="table">
                <thead>
                    <tr>
                        <th>Ruang</th>
                        <th class="hide-md">Lokasi</th>
                        <th class="hide-sm">Jenis</th>
                        <th>Kapasitas</th>
                        <th class="hide-md">7 hari ke depan</th>
                        <th>Status</th>
                        <th></th>
                    </tr>
                </thead>
                <tbody>
                    ${list.map((f) => {
                        const upcoming = state.data.bookings.filter((b) => b.facilityId === f.id && b.date >= today && b.date <= weekEnd);
                        const approved = upcoming.filter((b) => b.status === 'APPROVED').length;
                        const waiting = upcoming.filter((b) => b.status === 'PENDING').length;
                        return `
                            <tr>
                                <td class="mid"><div class="cell-main">${esc(f.name)}</div><div class="cell-sub">${esc(f.code)}${!f.active && f.note ? ` · ${esc(f.note)}` : ''}</div></td>
                                <td class="mid hide-md">${esc(f.building)}</td>
                                <td class="mid hide-sm">${esc(f.type)}</td>
                                <td class="mid num">${f.capacity}</td>
                                <td class="mid hide-md num">${approved} terjadwal${waiting ? ` · <span class="warn-text">${waiting} menunggu</span>` : ''}</td>
                                <td class="mid">
                                    <label class="switch">
                                        <input type="checkbox" data-toggle="${f.id}" ${f.active ? 'checked' : ''}>
                                        <span class="track"></span>
                                        <span>${f.active ? 'Aktif' : 'Nonaktif'}</span>
                                    </label>
                                </td>
                                <td class="mid ta-r"><button type="button" class="btn btn-sm btn-ghost" data-edit="${f.id}">Ubah</button></td>
                            </tr>`;
                    }).join('')}
                </tbody>
            </table>`;

        $$('[data-edit]', box).forEach((btn) => btn.addEventListener('click', () => openFacilityForm(Number(btn.dataset.edit))));
        $$('[data-toggle]', box).forEach((input) => input.addEventListener('change', async () => {
            const f = facilityById(Number(input.dataset.toggle));
            if (f.active) {
                const waiting = state.data.bookings.filter((b) => b.facilityId === f.id && b.status === 'PENDING' && b.date >= todayISO()).length;
                if (waiting) {
                    const ok = await confirmDialog({
                        title: `Nonaktifkan ${esc(f.name)}?`,
                        message: `Masih ada ${waiting} pengajuan menunggu untuk ruang ini. Pengajuan tetap ada di antrean, tetapi mahasiswa tidak bisa mengajukan peminjaman baru.`,
                        confirmText: 'Nonaktifkan',
                        danger: true
                    });
                    if (!ok) { input.checked = true; return; }
                }
            }
            const nextActive = !f.active;
            if (state.facilitiesRemote) {
                try {
                    const res = await fetch(`api/facilities/index.php?id=${f.id}`, {
                        method: 'PUT',
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            name: f.name,
                            type: f.type,
                            capacity: f.capacity,
                            active: nextActive,
                            description: f.note || f.building
                        })
                    });
                    const json = await res.json();
                    if (!res.ok || !json.success) {
                        input.checked = f.active;
                        toast(json.message || 'Gagal memperbarui status fasilitas.');
                        return;
                    }
                } catch {
                    input.checked = f.active;
                    toast('Gagal menghubungi API fasilitas.');
                    return;
                }
            }
            f.active = nextActive;
            saveData();
            drawFacilityTable();
            toast(`${f.name} ${f.active ? 'diaktifkan' : 'dinonaktifkan'}.`);
        }));
    }

    function openFacilityForm(id) {
        if (!isAdmin()) return;
        const f = id ? facilityById(id) : null;

        openDrawer({
            title: f ? 'Ubah data ruang' : 'Tambah ruang',
            subtitle: f ? `${esc(f.code)} · ${esc(f.building)}` : 'Ruang baru langsung muncul di jadwal mahasiswa jika aktif.',
            body: `
                <form id="fcForm" novalidate>
                    <div class="field">
                        <label for="fcName">Nama ruang</label>
                        <input id="fcName" class="input" value="${esc(f ? f.name : '')}" placeholder="cth. Ruang Diskusi B-208">
                        <small class="field-err" id="fcNameErr"></small>
                    </div>
                    <div class="row2">
                        <div class="field">
                            <label for="fcCode">Kode</label>
                            <input id="fcCode" class="input" value="${esc(f ? f.code : '')}" placeholder="cth. B-208">
                            <small class="field-err" id="fcCodeErr"></small>
                        </div>
                        <div class="field">
                            <label for="fcCap">Kapasitas</label>
                            <input id="fcCap" class="input" type="number" min="1" max="1000" inputmode="numeric" value="${f ? f.capacity : ''}" placeholder="orang">
                            <small class="field-err" id="fcCapErr"></small>
                        </div>
                    </div>
                    <div class="field">
                        <label for="fcBuilding">Lokasi</label>
                        <input id="fcBuilding" class="input" value="${esc(f ? f.building : '')}" placeholder="cth. Gedung B Lt. 2">
                        <small class="field-err" id="fcBuildingErr"></small>
                    </div>
                    <div class="field">
                        <label for="fcType">Jenis</label>
                        <select id="fcType" class="input">
                            ${FACILITY_TYPES.map((t) => `<option ${f && f.type === t ? 'selected' : ''}>${t}</option>`).join('')}
                        </select>
                    </div>
                    <div class="field">
                        <label for="fcNote">Catatan <span class="muted">(opsional)</span></label>
                        <input id="fcNote" class="input" value="${esc(f ? f.note : '')}" placeholder="cth. Proyektor sedang diperbaiki">
                        <small class="field-hint">Ditampilkan ke mahasiswa ketika ruang nonaktif.</small>
                    </div>
                    <label class="check"><input type="checkbox" id="fcActive" ${!f || f.active ? 'checked' : ''}> Ruang bisa dipinjam</label>
                </form>`,
            footer: `
                <button type="button" class="btn" data-close>Batal</button>
                <button type="submit" form="fcForm" class="btn btn-primary">${f ? 'Simpan perubahan' : 'Tambah ruang'}</button>`
        });

        const field = (key) => $(`#fc${key}`);
        const setErr = (key, msg) => {
            $(`#fc${key}Err`).textContent = msg || '';
            field(key).classList.toggle('invalid', !!msg);
        };
        ['Name', 'Code', 'Cap', 'Building'].forEach((k) => field(k).addEventListener('input', () => setErr(k, '')));

        $('#fcForm').addEventListener('submit', async (e) => {
            e.preventDefault();
            const name = field('Name').value.trim();
            const code = field('Code').value.trim().toUpperCase();
            const capacity = parseInt(field('Cap').value, 10);
            const building = field('Building').value.trim();
            let valid = true;

            if (name.length < 3) { setErr('Name', 'Nama ruang minimal 3 karakter.'); valid = false; }
            if (!code) { setErr('Code', 'Kode wajib diisi.'); valid = false; }
            else if (state.data.facilities.some((x) => x.code.toUpperCase() === code && (!f || x.id !== f.id))) { setErr('Code', 'Kode sudah dipakai ruang lain.'); valid = false; }
            if (!capacity || capacity < 1 || capacity > 1000) { setErr('Cap', 'Isi angka 1–1000.'); valid = false; }
            if (!building) { setErr('Building', 'Lokasi wajib diisi.'); valid = false; }

            if (!valid) {
                const firstInvalid = $('#fcForm .invalid');
                if (firstInvalid) firstInvalid.focus();
                return;
            }

            const values = {
                name, code, capacity, building,
                type: field('Type').value,
                note: field('Note').value.trim(),
                active: field('Active').checked
            };

            if (state.facilitiesRemote) {
                try {
                    const url = f ? `api/facilities/index.php?id=${f.id}` : 'api/facilities/index.php';
                    const method = f ? 'PUT' : 'POST';
                    const res = await fetch(url, {
                        method,
                        headers: { 'Content-Type': 'application/json' },
                        body: JSON.stringify({
                            name: values.name,
                            type: values.type,
                            capacity: values.capacity,
                            active: values.active,
                            description: values.note || values.building
                        })
                    });
                    const json = await res.json();
                    if (!res.ok || !json.success) {
                        setErr('Name', json.message || 'Gagal menyimpan fasilitas.');
                        field('Name').focus();
                        return;
                    }
                    await syncFacilitiesFromApi();
                    closeDrawer();
                    renderPage();
                    toast(f ? 'Perubahan ruang disimpan ke database.' : `${name} ditambahkan ke database.`);
                    return;
                } catch {
                    toast('Gagal menghubungi API fasilitas.');
                    return;
                }
            }

            if (f) Object.assign(f, values);
            else state.data.facilities.push({ id: nextId(state.data.facilities, 0), ...values });

            saveData();
            closeDrawer();
            renderPage();
            toast(f ? 'Perubahan ruang disimpan.' : `${name} ditambahkan.`);
        });
    }

    // ---------------------------------------------------------
    // Akun & hak akses
    // ---------------------------------------------------------
    function renderAccount(page) {
        const u = me();
        const admin = isAdmin();
        const lecturer = isLecturer();
        const perms = [
            ['Melihat jadwal pemakaian ruang & jadwal kuliah live', true],
            ['Mengajukan peminjaman setelah jam mata kuliah selesai', !admin],
            ['Mengajukan peminjaman di jam kosong mana saja (bebas)', lecturer],
            ['Mata kuliah pengganti (wajib konfirmasi Bagian Akademik)', lecturer],
            ['Membatalkan pengajuan milik sendiri', !admin],
            ['Menyetujui atau menolak pengajuan', admin],
            ['Menambah dan mengubah data ruang', admin]
        ];
        const roleLong = admin ? 'Admin sarana prasarana' : lecturer ? 'Dosen' : 'Mahasiswa';

        page.innerHTML = `
            <div class="page-head">
                <div>
                    <h1>Akun</h1>
                    <p>Data akun dan hak akses yang berlaku untuk peranmu.</p>
                </div>
            </div>

            <div class="cols">
                <section class="panel">
                    <div class="panel-head"><h2>Profil</h2></div>
                    <div class="panel-body">
                        <dl class="dl">
                            <dt>Nama</dt><dd>${esc(u.name)}</dd>
                            <dt>Email</dt><dd>${esc(u.email)}</dd>
                            <dt>Peran</dt><dd>${roleLong} <span class="muted small">(${esc(u.role)})</span></dd>
                            <dt>${admin || lecturer ? 'NIP' : 'NIM'}</dt><dd class="num">${esc(admin || lecturer ? u.nip : u.nim)}</dd>
                        </dl>
                    </div>
                </section>

                <section class="panel">
                    <div class="panel-head"><h2>Hak akses</h2></div>
                    <div class="panel-body">
                        <ul class="access">
                            ${perms.map(([label, allowed]) => `<li><span>${label}</span><span class="${allowed ? 'yes' : 'no'}">${allowed ? 'Diizinkan' : 'Tidak'}</span></li>`).join('')}
                        </ul>
                    </div>
                </section>
            </div>

            <section class="panel" style="margin-top:16px">
                <div class="panel-head"><h2>Sesi</h2></div>
                <div class="panel-body session">
                    <dl class="dl">
                        <dt>Masuk sejak</dt><dd>${stamp(state.session.loginAt)}</dd>
                        <dt>Autentikasi</dt><dd>${esc(state.session.source)}</dd>
                        <dt>Data fasilitas</dt><dd>${state.facilitiesRemote ? 'Server PHP · MySQL' : 'Data demo lokal'}</dd>
                        <dt>API peminjaman</dt><dd>${esc(state.bookingsApiSource)}</dd>
                    </dl>
                    <div class="session-actions">
                        <button type="button" class="btn" id="acReset">Reset data demo</button>
                        <button type="button" class="btn btn-danger-outline" id="acLogout">Keluar</button>
                    </div>
                </div>
            </section>`;

        $('#acReset').addEventListener('click', resetDemo);
        $('#acLogout').addEventListener('click', logout);
    }

    // ---------------------------------------------------------
    // Event global
    // ---------------------------------------------------------
    document.addEventListener('click', (e) => {
        if (!e.target.closest('#sidebar') && !e.target.closest('#mobMenuBtn')) closeMenu();
    });

    document.addEventListener('keydown', (e) => {
        if (e.key !== 'Escape') return;
        if (!modal.hidden && modal.cancel) { modal.cancel(); return; }
        if (!layer.hidden) { closeDrawer(); return; }
        closeMenu();
    });

    route();
    syncFacilitiesFromApi();
    syncBookingsFromApi();
})();
