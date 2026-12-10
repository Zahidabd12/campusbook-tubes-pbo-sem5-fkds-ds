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
    const STORE_KEY = 'campusbook.demo.v2';
    const SESSION_KEY = 'campusbook.session';
    const REMEMBER_KEY = 'campusbook.rememberEmail';

    const OPEN_HOUR = 7;
    const CLOSE_HOUR = 21;
    const SPAN = CLOSE_HOUR - OPEN_HOUR;
    const MAX_HOURS = 4;

    const DEMO_USERS = [
        { id: 1, name: 'Zahid Abdullah Nur Mukhlihsin', email: 'zahid@campusbook.ac.id', password: 'student123', role: 'STUDENT', nim: '230101001', nip: '' },
        { id: 2, name: 'Admin Kampus', email: 'admin@campusbook.ac.id', password: 'admin123', role: 'ADMIN', nim: '', nip: '198501012010011001' }
    ];

    const VIEWS = {
        STUDENT: [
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
    const FACILITY_TYPES = ['Ruang Kelas', 'Ruang Diskusi', 'Laboratorium', 'Aula'];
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
        down: svg('<path d="m6 9 6 6 6-6"/>', 14)
    };
    const MARK = `<svg width="22" height="22" viewBox="0 0 24 24" aria-hidden="true"><rect x="2.5" y="4" width="19" height="17" rx="3" fill="none" stroke="currentColor" stroke-width="1.8"/><path d="M2.5 9h19M8 2.5v3M16 2.5v3" stroke="currentColor" stroke-width="1.8" stroke-linecap="round"/><rect x="6" y="12" width="7" height="5" rx="1" fill="currentColor"/></svg>`;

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
    const hourLabel = (h) => `${pad(h)}.00`;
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
                { id: 1, name: 'Lab Rekayasa Perangkat Lunak', code: 'INF-201', building: 'Gedung Informatika Lt. 2', type: 'Laboratorium', capacity: 40, active: true, note: '' },
                { id: 2, name: 'Lab Jaringan Komputer', code: 'INF-305', building: 'Gedung Informatika Lt. 3', type: 'Laboratorium', capacity: 35, active: false, note: 'Penggantian perangkat switch' },
                { id: 3, name: 'Ruang Diskusi B-204', code: 'B-204', building: 'Gedung B Lt. 2', type: 'Ruang Diskusi', capacity: 12, active: true, note: '' },
                { id: 4, name: 'Ruang Diskusi B-206', code: 'B-206', building: 'Gedung B Lt. 2', type: 'Ruang Diskusi', capacity: 12, active: true, note: '' },
                { id: 5, name: 'Ruang Kelas C-101', code: 'C-101', building: 'Gedung C Lt. 1', type: 'Ruang Kelas', capacity: 60, active: true, note: '' },
                { id: 6, name: 'Aula Serbaguna', code: 'AULA-3', building: 'Gedung Rektorat Lt. 3', type: 'Aula', capacity: 200, active: true, note: '' }
            ],
            bookings: [
                mk(1001, 1, 0, 8, 10, 'APPROVED', people.nadia, 'Praktikum pengganti Basis Data', 32, 50),
                mk(1002, 3, 0, 13, 15, 'APPROVED', people.zahid, 'Rapat kelompok tugas besar PBO', 5, 30),
                mk(1003, 5, 0, 18, 20, 'PENDING', people.raka, 'Kelas tambahan Kalkulus dari HIMA', 65, 6),
                mk(1011, 6, 0, 15, 18, 'APPROVED', people.salsa, 'Rapat pleno BEM', 90, 70),
                mk(1004, 6, 1, 9, 12, 'PENDING', people.zahid, 'Seminar kecil UKM Robotika', 120, 4),
                mk(1005, 6, 1, 10, 13, 'PENDING', people.salsa, 'Gladi bersih wisuda fakultas', 180, 2),
                mk(1006, 3, 1, 15, 17, 'APPROVED', people.raka, 'Diskusi persiapan lomba Gemastik', 6, 28),
                mk(1007, 1, 2, 13, 16, 'PENDING', people.zahid, 'Latihan presentasi tugas besar', 6, 1),
                mk(1009, 5, 3, 8, 11, 'APPROVED', people.nadia, 'Asistensi praktikum Struktur Data', 40, 40),
                mk(1008, 4, -2, 9, 11, 'REJECTED', people.zahid, 'Belajar bersama persiapan UTS', 4, 72, 'Ruang dipakai ujian susulan program studi.'),
                mk(1010, 4, -5, 13, 15, 'CANCELLED', people.zahid, 'Konsultasi proyek dengan dosen wali', 3, 140)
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
        view: null,
        scheduleDate: todayISO(),
        scheduleType: 'ALL',
        requestFilter: 'ALL',
        facilityQuery: '',
        facilityType: 'ALL'
    };

    const app = document.getElementById('app');
    const layer = document.getElementById('layer');
    const modal = document.getElementById('modal');

    const me = () => state.session.user;
    const isAdmin = () => !!state.session && state.session.user.role === 'ADMIN';
    const facilityById = (id) => state.data.facilities.find((f) => f.id === id);
    const bookingById = (id) => state.data.bookings.find((b) => b.id === id);
    const isLive = (b) => b.status === 'PENDING' || b.status === 'APPROVED';
    const overlaps = (a, b) => a.facilityId === b.facilityId && a.date === b.date && a.start < b.end && b.start < a.end;

    function conflictsFor(candidate, statuses = ['PENDING', 'APPROVED']) {
        return state.data.bookings.filter((b) => b.id !== candidate.id && statuses.includes(b.status) && overlaps(b, candidate));
    }

    const nextId = (list, min) => Math.max(min, ...list.map((x) => x.id)) + 1;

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
                toast(`Halaman itu khusus ${isAdmin() ? 'mahasiswa' : 'admin'}.`);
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
                <header class="login-top">
                    <span class="brand">${MARK}<span>CampusBook</span></span>
                    <span class="muted small">Layanan Sarana &amp; Prasarana Kampus</span>
                </header>

                <main class="login-main">
                    <form class="login-form" id="loginForm" novalidate>
                        <h1>Masuk</h1>
                        <p class="lede">Pinjam ruang kelas, laboratorium, dan aula tanpa perlu datang ke bagian umum.</p>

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
                                            <strong>${u.role === 'ADMIN' ? 'Admin' : 'Mahasiswa'}</strong>
                                            <code>${u.email} · ${u.password}</code>
                                        </div>
                                        <button type="button" class="btn btn-sm" data-demo="${u.email}">Pakai</button>
                                    </div>`).join('')}
                            </div>
                        </details>
                    </form>
                </main>

                <footer class="login-foot">
                    <span>&copy; 2026 CampusBook</span>
                    <span>Tugas Besar Pemrograman Berbasis Objek</span>
                </footer>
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

        app.innerHTML = `
            <header class="topbar">
                <div class="topbar-inner">
                    <a class="brand" href="#/${defaultView()}">${MARK}<span class="brand-text">CampusBook</span></a>
                    <nav class="mainnav" aria-label="Menu utama">
                        ${nav.map((v) => `
                            <a href="#/${v.id}" data-view="${v.id}">${v.label}${v.id === 'antrean' ? '<span class="count" id="queueCount" hidden></span>' : ''}</a>`).join('')}
                    </nav>
                    <div class="usermenu">
                        <button type="button" class="user-btn" id="userBtn" aria-haspopup="menu" aria-expanded="false">
                            <span class="avatar ${admin ? 'admin' : ''}">${esc(initials(u.name))}</span>
                            <span class="user-btn-name">${esc(firstName(u.name))}</span>
                            ${ICON.down}
                        </button>
                        <div class="menu" id="userMenu" role="menu" hidden>
                            <div class="menu-head">
                                <strong>${esc(u.name)}</strong>
                                <span>${esc(u.email)}</span>
                                <span>${admin ? `Admin · NIP ${esc(u.nip)}` : `Mahasiswa · NIM ${esc(u.nim)}`}</span>
                            </div>
                            <a href="#/akun" role="menuitem">Akun &amp; hak akses</a>
                            <button type="button" role="menuitem" data-act="reset">Reset data demo</button>
                            <div class="menu-sep"></div>
                            <button type="button" role="menuitem" class="menu-danger" data-act="logout">Keluar</button>
                        </div>
                    </div>
                </div>
            </header>
            <main class="page" id="page"></main>`;

        const btn = $('#userBtn');
        const menu = $('#userMenu');
        btn.addEventListener('click', (e) => {
            e.stopPropagation();
            const willOpen = menu.hidden;
            menu.hidden = !willOpen;
            btn.setAttribute('aria-expanded', String(willOpen));
        });
        menu.addEventListener('click', (e) => {
            const act = e.target.closest('[data-act]');
            if (!act) return;
            closeMenu();
            if (act.dataset.act === 'logout') logout();
            if (act.dataset.act === 'reset') resetDemo();
        });

        renderPage();
    }

    function closeMenu() {
        const menu = $('#userMenu');
        if (menu && !menu.hidden) {
            menu.hidden = true;
            $('#userBtn').setAttribute('aria-expanded', 'false');
        }
    }

    function renderPage() {
        const page = $('#page');
        if (!page) return;
        closeMenu();

        $$('.mainnav a').forEach((a) => a.classList.toggle('on', a.dataset.view === state.view));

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
        const facilities = state.data.facilities.filter((f) => state.scheduleType === 'ALL' || f.type === state.scheduleType);
        const dayBookings = live.filter((b) => b.date === date);

        const now = new Date();
        const nowH = now.getHours() + now.getMinutes() / 60;
        const showNow = date === today && nowH >= OPEN_HOUR && nowH <= CLOSE_HOUR;
        const pct = (h) => ((h - OPEN_HOUR) / SPAN) * 100;

        const weekMonths = [...new Set(days.map((d) => { const x = parseDate(d); return `${MON_LONG[x.getMonth()]} ${x.getFullYear()}`; }))];

        const row = (f, index) => {
            const fb = dayBookings.filter((b) => b.facilityId === f.id).sort((a, b) => a.start - b.start || a.end - b.end);

            // Susun blok yang saling tumpang-tindih ke lajur berbeda agar tidak saling menutupi.
            const laneEnds = [];
            const laneOf = new Map();
            fb.forEach((b) => {
                let lane = laneEnds.findIndex((end) => end <= b.start);
                if (lane === -1) { lane = laneEnds.length; laneEnds.push(0); }
                laneEnds[lane] = b.end;
                laneOf.set(b.id, lane);
            });
            const lanes = Math.max(1, laneEnds.length);
            const canBook = !admin && f.active && date >= today;

            let slots = '';
            if (canBook) {
                slots = `<div class="slots">${Array.from({ length: SPAN }, (_, i) => {
                    const h = OPEN_HOUR + i;
                    const past = date === today && h <= now.getHours();
                    const taken = fb.some((b) => h >= b.start && h < b.end);
                    return `<button type="button" class="slot" data-fid="${f.id}" data-hour="${h}" data-label="${hourLabel(h)}" ${past || taken ? 'disabled' : ''} aria-label="Ajukan ${esc(f.name)} pukul ${hourLabel(h)}"></button>`;
                }).join('')}</div>`;
            }

            const blocks = fb.map((b) => {
                const mine = b.email === myEmail;
                const open = admin || mine;
                const cls = (mine ? `blk-mine${b.status === 'PENDING' ? ' is-pending' : ''}` : (b.status === 'APPROVED' ? 'blk-approved' : 'blk-pending')) + (lanes > 1 ? ' stacked' : '');
                const text = open ? esc(b.purpose) : (b.status === 'APPROVED' ? 'Terpakai' : 'Sedang diajukan');
                const tip = `${timeRange(b)} · ${STATUS_LABEL[b.status]}${open ? ` · ${b.purpose}` : ''}`;
                const lane = laneOf.get(b.id);
                const vertical = lanes > 1
                    ? `;top:calc(6px + (100% - 12px) * ${lane} / ${lanes});bottom:auto;height:calc((100% - 12px) / ${lanes} - 3px)`
                    : '';
                const style = `left:calc(${pct(b.start)}% + 2px);width:calc(${((b.end - b.start) / SPAN) * 100}% - 4px)${vertical}`;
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
                        <span>${esc(f.code)} · ${f.capacity} orang</span>
                    </div>
                    <div class="tl-track" style="min-height:${60 + (lanes - 1) * 46}px">${slots}${blocks}${off}${nowLine}</div>
                </div>`;
        };

        page.innerHTML = `
            <div class="page-head">
                <div>
                    <h1>Jadwal ruang</h1>
                    <p>${admin ? 'Pemakaian ruang per hari, termasuk pengajuan yang belum diputuskan.' : 'Klik jam yang masih kosong untuk mengajukan peminjaman.'}</p>
                </div>
                ${admin ? '' : '<button type="button" class="btn btn-primary" id="schedNew">Ajukan peminjaman</button>'}
            </div>

            <div class="sched-bar">
                <div class="week">
                    <button type="button" class="icon-btn" id="wkPrev" aria-label="Minggu sebelumnya">${ICON.left}</button>
                    <div class="week-days">
                        ${days.map((ds) => {
                            const d = parseDate(ds);
                            const n = live.filter((b) => b.date === ds).length;
                            return `<button type="button" class="day ${ds === date ? 'on' : ''} ${ds === today ? 'today' : ''} ${ds < today ? 'past' : ''}" data-date="${ds}" aria-label="${dateLong(ds)}">
                                <small>${DAY_SHORT[d.getDay()]}</small>
                                <strong>${d.getDate()}</strong>
                                <em>${n ? `${n} jadwal` : ''}</em>
                            </button>`;
                        }).join('')}
                    </div>
                    <button type="button" class="icon-btn" id="wkNext" aria-label="Minggu berikutnya">${ICON.right}</button>
                </div>
                <div class="sched-tools">
                    <span class="muted small month">${weekMonths.join(' – ')}</span>
                    ${date !== today ? '<button type="button" class="btn btn-sm" id="goToday">Hari ini</button>' : ''}
                    <select class="input input-sm input-auto" id="typeFilter" aria-label="Jenis ruang">
                        <option value="ALL">Semua jenis</option>
                        ${FACILITY_TYPES.map((t) => `<option value="${t}" ${state.scheduleType === t ? 'selected' : ''}>${t}</option>`).join('')}
                    </select>
                </div>
            </div>

            <div class="panel">
                <div class="sched-caption">
                    <strong>${dateLong(date)}</strong>
                    <div class="legend">
                        <span><i class="lg-approved"></i>Disetujui</span>
                        <span><i class="lg-pending"></i>Menunggu</span>
                        ${admin ? '' : '<span><i class="lg-mine"></i>Milikmu</span>'}
                        <span><i class="lg-off"></i>Tidak tersedia</span>
                    </div>
                </div>
                <div class="tl">
                    <div class="tl-grid">
                        <div class="tl-head">
                            <div class="tl-head-label">Ruang</div>
                            <div class="tl-hours">${Array.from({ length: SPAN }, (_, i) => `<span style="left:${pct(OPEN_HOUR + i)}%">${pad(OPEN_HOUR + i)}</span>`).join('')}</div>
                        </div>
                        ${facilities.length ? facilities.map(row).join('') : '<div class="empty"><strong>Tidak ada ruang</strong>Belum ada ruang untuk jenis ini.</div>'}
                    </div>
                </div>
            </div>`;

        $$('.day', page).forEach((b) => b.addEventListener('click', () => { state.scheduleDate = b.dataset.date; renderPage(); }));
        $('#wkPrev').addEventListener('click', () => { state.scheduleDate = isoDate(addDays(base, -7)); renderPage(); });
        $('#wkNext').addEventListener('click', () => { state.scheduleDate = isoDate(addDays(base, 7)); renderPage(); });
        const goToday = $('#goToday');
        if (goToday) goToday.addEventListener('click', () => { state.scheduleDate = today; renderPage(); });
        $('#typeFilter').addEventListener('change', (e) => { state.scheduleType = e.target.value; renderPage(); });

        const newBtn = $('#schedNew');
        if (newBtn) newBtn.addEventListener('click', () => openBookingForm({ date: date >= today ? date : today }));

        $$('.slot', page).forEach((s) => s.addEventListener('click', () => {
            const facilityId = Number(s.dataset.fid);
            const start = Number(s.dataset.hour);
            let end = Math.min(start + 2, CLOSE_HOUR);
            if (conflictsFor({ id: -1, facilityId, date, start, end }).length) end = start + 1;
            openBookingForm({ facilityId, date, start, end });
        }));

        $$('[data-booking]', page).forEach((b) => b.addEventListener('click', () => openBookingDetail(Number(b.dataset.booking))));
    }

    // ---------------------------------------------------------
    // Form pengajuan (mahasiswa)
    // ---------------------------------------------------------
    function openBookingForm(prefill = {}) {
        const active = state.data.facilities.filter((f) => f.active);
        if (!active.length) {
            toast('Belum ada ruang yang bisa dipinjam.');
            return;
        }

        const today = todayISO();
        const now = new Date();
        let date = prefill.date && prefill.date >= today ? prefill.date : today;
        let start = prefill.start;
        let end = prefill.end;

        if (start == null) {
            start = date === today ? Math.max(OPEN_HOUR, now.getHours() + 1) : 8;
            if (start > CLOSE_HOUR - 1) {
                date = isoDate(addDays(now, 1));
                start = 8;
            }
            end = Math.min(start + 2, CLOSE_HOUR);
        }

        const facilityId = prefill.facilityId && active.some((f) => f.id === prefill.facilityId) ? prefill.facilityId : active[0].id;
        const hourOptions = (from, to, selected) => {
            let html = '';
            for (let h = from; h <= to; h++) html += `<option value="${h}" ${h === selected ? 'selected' : ''}>${hourLabel(h)}</option>`;
            return html;
        };
        const facilityOptions = FACILITY_TYPES
            .map((t) => {
                const list = active.filter((f) => f.type === t);
                if (!list.length) return '';
                return `<optgroup label="${t}">${list.map((f) => `<option value="${f.id}" ${f.id === facilityId ? 'selected' : ''}>${esc(f.name)}</option>`).join('')}</optgroup>`;
            })
            .join('');

        openDrawer({
            title: 'Ajukan peminjaman',
            subtitle: 'Pengajuan akan ditinjau oleh admin sarana prasarana.',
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
                            <select id="bkStart" class="input">${hourOptions(OPEN_HOUR, CLOSE_HOUR - 1, start)}</select>
                        </div>
                        <div class="field">
                            <label for="bkEnd">Selesai</label>
                            <select id="bkEnd" class="input">${hourOptions(OPEN_HOUR + 1, CLOSE_HOUR, end)}</select>
                        </div>
                    </div>
                    <div id="bkCheck" aria-live="polite"></div>
                    <div class="field">
                        <label for="bkPeople">Jumlah peserta</label>
                        <input id="bkPeople" type="number" class="input" min="1" inputmode="numeric" placeholder="cth. 8">
                        <small class="field-err" id="bkPeopleErr"></small>
                    </div>
                    <div class="field">
                        <label for="bkPurpose">Keperluan</label>
                        <textarea id="bkPurpose" class="input" rows="3" maxlength="200" placeholder="cth. Rapat kelompok tugas besar PBO"></textarea>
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
        const myEmail = me().email;
        let attempted = false;

        const read = () => ({
            facilityId: Number(els.fac.value),
            date: els.date.value,
            start: Number(els.start.value),
            end: Number(els.end.value),
            people: parseInt(els.people.value, 10) || 0,
            purpose: els.purpose.value.trim()
        });

        function slotIssues(v) {
            const issues = [];
            const t = todayISO();
            if (!v.date) issues.push('Pilih tanggal peminjaman.');
            else if (v.date < t) issues.push('Tanggal yang dipilih sudah lewat.');
            else if (v.date === t && v.start <= new Date().getHours()) issues.push('Jam mulai sudah lewat untuk hari ini.');
            if (v.end <= v.start) issues.push('Jam selesai harus setelah jam mulai.');
            else if (v.end - v.start > MAX_HOURS) issues.push(`Durasi maksimal ${MAX_HOURS} jam untuk satu pengajuan.`);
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
            $('#bkFacInfo').textContent = `${f.building} · kapasitas ${f.capacity} orang`;
            $('#bkCount').textContent = `${els.purpose.value.length}/200`;

            const issues = slotIssues(v);
            const conflicts = v.date && v.end > v.start ? conflictsFor({ id: -1, ...v }) : [];

            let html;
            if (conflicts.length) {
                html = `<div class="note note-bad"><strong>Jam ini sudah terisi</strong><ul>${conflicts
                    .sort((a, b) => a.start - b.start)
                    .map((c) => `<li>${timeRange(c)} · ${c.status === 'APPROVED' ? 'sudah disetujui' : 'sedang diajukan'}${c.email === myEmail ? ' (pengajuanmu)' : ''}</li>`)
                    .join('')}</ul></div>`;
            } else if (issues.length) {
                html = `<div class="note note-warn">${issues.map(esc).join('<br>')}</div>`;
            } else {
                html = `<div class="note note-ok">Tersedia · ${dateShort(v.date)}, ${hourLabel(v.start)}–${hourLabel(v.end)} (${v.end - v.start} jam)</div>`;
            }
            $('#bkCheck').innerHTML = html;
            $('#bkSubmit').disabled = conflicts.length > 0 || issues.length > 0;

            if (attempted) validateFields(v, f);
        }

        Object.values(els).forEach((el) => {
            el.addEventListener('input', check);
            el.addEventListener('change', check);
        });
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
            state.data.bookings.push({
                id, facilityId: v.facilityId, date: v.date, start: v.start, end: v.end,
                status: 'PENDING', email: u.email, name: u.name, purpose: v.purpose, people: v.people,
                createdAt: at, reason: '', log: [{ at, text: 'Pengajuan dibuat' }]
            });
            saveData();
            closeDrawer();
            state.scheduleDate = v.date;
            renderPage();
            toast(`Pengajuan #${id} terkirim, menunggu persetujuan admin.`);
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
                    <dt>Jam</dt><dd class="num">${timeRange(b)} <span class="muted">(${b.end - b.start} jam)</span></dd>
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
                                        <td class="cell-purpose hide-sm">${esc(b.purpose)}${b.status === 'REJECTED' && b.reason ? `<div class="cell-sub bad-text">${esc(b.reason)}</div>` : ''}</td>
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
            if (approvedClash.length) flag = `<span class="q-flag">Bentrok dengan jadwal disetujui #${approvedClash[0].id}</span>`;
            else if (pendingClash.length) flag = `<span class="q-flag warn">Jam sama dengan pengajuan ${pendingClash.map((c) => `#${c.id}`).join(', ')}</span>`;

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
                    <select class="input input-sm input-auto" id="facType" aria-label="Jenis ruang">
                        <option value="ALL">Semua jenis</option>
                        ${FACILITY_TYPES.map((t) => `<option value="${t}" ${state.facilityType === t ? 'selected' : ''}>${t}</option>`).join('')}
                    </select>
                    <span class="muted small toolbar-count" id="facCount"></span>
                </div>
                <div id="facTable"></div>
            </div>`;

        $('#facNew').addEventListener('click', () => openFacilityForm(null));
        $('#facQuery').addEventListener('input', (e) => { state.facilityQuery = e.target.value; drawFacilityTable(); });
        $('#facType').addEventListener('change', (e) => { state.facilityType = e.target.value; drawFacilityTable(); });
        drawFacilityTable();
    }

    function drawFacilityTable() {
        const box = $('#facTable');
        if (!box) return;
        const q = state.facilityQuery.trim().toLowerCase();
        const today = todayISO();
        const weekEnd = isoDate(addDays(new Date(), 6));
        const list = state.data.facilities.filter((f) =>
            (state.facilityType === 'ALL' || f.type === state.facilityType) &&
            (!q || `${f.name} ${f.code} ${f.building}`.toLowerCase().includes(q)));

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
            f.active = !f.active;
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

        $('#fcForm').addEventListener('submit', (e) => {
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
        const perms = [
            ['Melihat jadwal pemakaian ruang', true],
            ['Mengajukan peminjaman ruang', !admin],
            ['Membatalkan pengajuan milik sendiri', !admin],
            ['Menyetujui atau menolak pengajuan', admin],
            ['Menambah dan mengubah data ruang', admin]
        ];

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
                            <dt>Peran</dt><dd>${admin ? 'Admin sarana prasarana' : 'Mahasiswa'} <span class="muted small">(${esc(u.role)})</span></dd>
                            <dt>${admin ? 'NIP' : 'NIM'}</dt><dd class="num">${esc(admin ? u.nip : u.nim)}</dd>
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
        if (!e.target.closest('.usermenu')) closeMenu();
    });

    document.addEventListener('keydown', (e) => {
        if (e.key !== 'Escape') return;
        if (!modal.hidden && modal.cancel) { modal.cancel(); return; }
        if (!layer.hidden) { closeDrawer(); return; }
        closeMenu();
    });

    route();
})();
