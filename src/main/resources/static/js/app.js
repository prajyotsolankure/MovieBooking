const state = {
    token: localStorage.getItem('cinebook_token'),
    user: JSON.parse(localStorage.getItem('cinebook_user') || 'null'),
    city: '',
    comingSoon: false,
    movies: [],
    watchlistIds: new Set(),
    selectedMovie: null,
    showtimes: [],
    selectedDate: '',
    selectedShowtimeId: null,
    seatMap: null,
    selectedSeatIds: new Set(),
    activeBooking: null,
    snacks: [],
    selectedSnacks: new Map(), // snackItemId -> quantity
    promoInput: '',
    promoPreview: null,
    paymentMethod: 'UPI',
    countdownTimer: null,
    events: [],
    eventCategory: '',
    accountTab: 'movies'
};

const POSTER_GRADIENTS = [
    'linear-gradient(135deg, #0f172a 0%, #334155 100%)',
    'linear-gradient(135deg, #881337 0%, #be123c 100%)',
    'linear-gradient(135deg, #1e3a8a 0%, #2563eb 100%)',
    'linear-gradient(135deg, #064e3b 0%, #059669 100%)',
    'linear-gradient(135deg, #4c1d95 0%, #7c3aed 100%)',
    'linear-gradient(135deg, #7c2d12 0%, #d97706 100%)'
];

let searchDebounce = null;
let eventDebounce = null;

document.addEventListener('DOMContentLoaded', async () => {
    await refreshCurrentUser();
    renderAuthArea();
    await Promise.all([loadFilters(), loadSnacks()]);
    if (state.user) await loadWatchlistIds();
    await loadMovies();
    initAdminDefaultDates();
});

function initAdminDefaultDates() {
    const releaseInput = document.getElementById('m-release');
    if (releaseInput) releaseInput.value = new Date().toISOString().split('T')[0];
    const dtInput = document.getElementById('st-datetime');
    if (dtInput) {
        const tomorrow = new Date(Date.now() + 86400000);
        tomorrow.setHours(19, 30, 0, 0);
        dtInput.value = tomorrow.toISOString().slice(0, 16);
    }
}

/* ---------------- API CLIENT ---------------- */
async function api(path, options = {}) {
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (state.token) {
        headers['Authorization'] = `Bearer ${state.token}`;
    }

    const res = await fetch(path, { ...options, headers });
    if (res.status === 204) return null;

    const text = await res.text();
    const data = text ? JSON.parse(text) : null;

    if (!res.ok) {
        if (res.status === 401 && state.token) {
            logout(false);
        }
        throw new Error(data?.message || `Request failed (${res.status})`);
    }
    return data;
}

async function refreshCurrentUser() {
    if (!state.token) return;
    try {
        const summary = await api('/api/v1/auth/me');
        state.user = summary;
        localStorage.setItem('cinebook_user', JSON.stringify(summary));
    } catch {
        // Token expired or invalid; api() clears session
    }
}

/* ---------------- NAVIGATION ---------------- */
function navigateTo(view) {
    if ((view === 'bookings' || view === 'watchlist') && !state.user) {
        openAuthModal('login');
        showToast('Please sign in to continue.', 'error');
        return;
    }
    if (view === 'admin' && state.user?.role !== 'ADMIN') {
        showToast('Admin access required.', 'error');
        return;
    }

    document.querySelectorAll('.view').forEach(el => el.classList.add('hidden'));
    document.querySelectorAll('.nav-btn').forEach(btn => {
        btn.classList.toggle('active', btn.dataset.view === view);
    });

    if (view !== 'booking-flow') stopCountdown();

    if (view === 'movies') {
        document.getElementById('view-movies').classList.remove('hidden');
        loadMovies();
    } else if (view === 'events') {
        document.getElementById('view-events').classList.remove('hidden');
        loadEvents();
    } else if (view === 'offers') {
        document.getElementById('view-offers').classList.remove('hidden');
        loadOffers();
    } else if (view === 'watchlist') {
        document.getElementById('view-watchlist').classList.remove('hidden');
        loadWatchlistPage();
    } else if (view === 'booking-flow') {
        document.getElementById('view-booking-flow').classList.remove('hidden');
    } else if (view === 'bookings') {
        document.getElementById('view-bookings').classList.remove('hidden');
        loadAccountDashboard();
    } else if (view === 'admin') {
        document.getElementById('view-admin').classList.remove('hidden');
        loadAdminDashboard();
    }
}

/* ---------------- AUTH ---------------- */
function renderAuthArea() {
    const area = document.getElementById('auth-area');
    const adminBtn = document.getElementById('nav-admin-btn');

    if (state.user) {
        adminBtn.classList.toggle('hidden', state.user.role !== 'ADMIN');
        const bal = Number(state.user.walletBalance || 0).toFixed(0);
        area.innerHTML = `
            <span class="wallet-pill" title="CineBook Wallet Balance" onclick="navigateTo('bookings')">₹${bal}</span>
            <div class="user-chip">
                <span>${escapeHtml(state.user.fullName)}</span>
                <span class="role-tag">${escapeHtml(state.user.role)}</span>
            </div>
            <button class="btn btn-outline btn-sm" onclick="logout(true)">Sign Out</button>
        `;
    } else {
        adminBtn.classList.add('hidden');
        area.innerHTML = `
            <button class="btn btn-outline btn-sm" onclick="openAuthModal('login')">Sign In</button>
            <button class="btn btn-primary btn-sm" onclick="openAuthModal('register')">Sign Up</button>
        `;
    }
}

function openAuthModal(tab = 'login') {
    switchAuthTab(tab);
    document.getElementById('auth-modal').classList.remove('hidden');
}

function closeAuthModal() {
    document.getElementById('auth-modal').classList.add('hidden');
}

function switchAuthTab(tab) {
    document.getElementById('tab-login').classList.toggle('active', tab === 'login');
    document.getElementById('tab-register').classList.toggle('active', tab === 'register');
    document.getElementById('login-form').classList.toggle('hidden', tab !== 'login');
    document.getElementById('register-form').classList.toggle('hidden', tab !== 'register');
    document.getElementById('auth-modal-title').textContent =
        tab === 'login' ? 'Sign in to CineBook' : 'Create your CineBook account';
}

function fillDemo(type) {
    if (type === 'admin') {
        document.getElementById('login-email').value = 'admin@cinebook.com';
        document.getElementById('login-password').value = 'Admin@123';
    } else {
        document.getElementById('login-email').value = 'user@cinebook.com';
        document.getElementById('login-password').value = 'User@123';
    }
}

async function handleLogin(e) {
    e.preventDefault();
    try {
        const res = await api('/api/v1/auth/login', {
            method: 'POST',
            body: JSON.stringify({
                email: document.getElementById('login-email').value,
                password: document.getElementById('login-password').value
            })
        });
        await saveSession(res);
        closeAuthModal();
        showToast(`Welcome back, ${res.user.fullName}!`, 'success');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleRegister(e) {
    e.preventDefault();
    try {
        const res = await api('/api/v1/auth/register', {
            method: 'POST',
            body: JSON.stringify({
                fullName: document.getElementById('reg-name').value,
                email: document.getElementById('reg-email').value,
                phone: document.getElementById('reg-phone').value,
                password: document.getElementById('reg-password').value
            })
        });
        await saveSession(res);
        closeAuthModal();
        showToast('Account created successfully!', 'success');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function saveSession(authRes) {
    state.token = authRes.token;
    state.user = authRes.user;
    localStorage.setItem('cinebook_token', authRes.token);
    localStorage.setItem('cinebook_user', JSON.stringify(authRes.user));
    renderAuthArea();
    await loadWatchlistIds();
    loadMovies();
}

function logout(showMsg) {
    state.token = null;
    state.user = null;
    state.watchlistIds.clear();
    localStorage.removeItem('cinebook_token');
    localStorage.removeItem('cinebook_user');
    renderAuthArea();
    navigateTo('movies');
    if (showMsg) showToast('Signed out.');
}

/* ---------------- MOVIES & WATCHLIST ---------------- */
async function loadFilters() {
    try {
        const data = await api('/api/v1/movies/filters');
        populateSelect('genre-filter', data.genres, 'All Genres');
        populateSelect('language-filter', data.languages, 'All Languages');
        populateSelect('city-filter', data.cities, 'All Cities');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function populateSelect(id, items, defaultLabel) {
    const sel = document.getElementById(id);
    const current = sel.value;
    sel.innerHTML = `<option value="">${defaultLabel}</option>` +
        items.map(v => `<option value="${escapeHtml(v)}">${escapeHtml(v)}</option>`).join('');
    if (items.includes(current)) sel.value = current;
}

function setComingSoonFilter(flag) {
    state.comingSoon = flag;
    document.getElementById('tab-now-showing').classList.toggle('active', !flag);
    document.getElementById('tab-coming-soon').classList.toggle('active', flag);
    loadMovies();
}

function debouncedLoadMovies() {
    clearTimeout(searchDebounce);
    searchDebounce = setTimeout(loadMovies, 250);
}

function resetMovieFilters() {
    document.getElementById('search-input').value = '';
    document.getElementById('genre-filter').value = '';
    document.getElementById('language-filter').value = '';
    document.getElementById('format-filter').value = '';
    loadMovies();
}

function onCityChange() {
    state.city = document.getElementById('city-filter').value;
    if (state.selectedMovie && !document.getElementById('view-booking-flow').classList.contains('hidden')) {
        loadShowtimesForCurrentMovie();
    }
    if (!document.getElementById('view-events').classList.contains('hidden')) {
        loadEvents();
    }
}

async function loadWatchlistIds() {
    if (!state.user) return;
    try {
        const items = await api('/api/v1/watchlist');
        state.watchlistIds = new Set(items.map(m => m.id));
    } catch {}
}

async function toggleWatchlist(movieId, e) {
    if (e) e.stopPropagation();
    if (!state.user) {
        openAuthModal('login');
        showToast('Sign in to save movies to your watchlist.', 'error');
        return;
    }
    try {
        if (state.watchlistIds.has(movieId)) {
            await api(`/api/v1/watchlist/${movieId}`, { method: 'DELETE' });
            state.watchlistIds.delete(movieId);
            showToast('Removed from watchlist.');
        } else {
            await api(`/api/v1/watchlist/${movieId}`, { method: 'POST' });
            state.watchlistIds.add(movieId);
            showToast('Added to watchlist!', 'success');
        }
        renderMovies(state.movies, 'movies-grid');
        if (!document.getElementById('view-watchlist').classList.contains('hidden')) {
            loadWatchlistPage();
        }
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadMovies() {
    const search = document.getElementById('search-input').value.trim();
    const genre = document.getElementById('genre-filter').value;
    const language = document.getElementById('language-filter').value;
    const format = document.getElementById('format-filter').value;

    const params = new URLSearchParams({ size: 24, comingSoon: state.comingSoon });
    if (search) params.set('search', search);
    if (genre) params.set('genre', genre);
    if (language) params.set('language', language);
    if (format) params.set('format', format);

    try {
        const page = await api(`/api/v1/movies?${params}`);
        state.movies = page.content;
        renderMovies(page.content, 'movies-grid');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadWatchlistPage() {
    try {
        const list = await api('/api/v1/watchlist');
        state.watchlistIds = new Set(list.map(m => m.id));
        renderMovies(list, 'watchlist-grid', 'Your watchlist is empty. Tap the heart icon on any movie to save it.');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function renderMovies(movies, containerId, emptyMsg = 'No movies match your current filters.') {
    const grid = document.getElementById(containerId);
    if (!movies.length) {
        grid.innerHTML = `<div class="card empty-state">${escapeHtml(emptyMsg)}</div>`;
        return;
    }

    grid.innerHTML = movies.map(m => {
        const saved = state.watchlistIds.has(m.id);
        const formats = (m.formats || '2D').split(',').map(f => `<span class="format-chip">${escapeHtml(f.trim())}</span>`).join('');
        return `
            <article class="card movie-card">
                <div class="movie-poster" style="background: ${POSTER_GRADIENTS[m.id % POSTER_GRADIENTS.length]}">
                    <div class="poster-badges">
                        <span class="badge-pill badge-dark">${escapeHtml(m.certification)}</span>
                        <div style="display:flex;gap:6px;align-items:center;">
                            <span class="badge-pill badge-rating">★ ${Number(m.rating).toFixed(1)} (${m.reviewCount})</span>
                            <button class="watchlist-btn ${saved ? 'saved' : ''}" title="Watchlist"
                                    onclick="toggleWatchlist(${m.id}, event)">${saved ? '♥' : '♡'}</button>
                        </div>
                    </div>
                    <div>
                        <div class="poster-genre">${escapeHtml(m.genre)}${m.comingSoon ? ' · COMING SOON' : ''}</div>
                        <div class="poster-title">${escapeHtml(m.title)}</div>
                    </div>
                </div>
                <div class="movie-body">
                    <div class="movie-meta">
                        <span>${escapeHtml(m.language)}</span>
                        <span>•</span>
                        <span>${m.durationMinutes} min</span>
                        <span>•</span>
                        <span>${formatDate(m.releaseDate)}</span>
                    </div>
                    <div class="format-chips">${formats}</div>
                    <p class="movie-desc">${escapeHtml(m.description)}</p>
                    <button class="btn btn-primary btn-block" onclick="openMovieBooking(${m.id})">
                        ${m.comingSoon ? 'View Details &amp; Reviews' : 'Book Tickets'}
                    </button>
                </div>
            </article>
        `;
    }).join('');
}

/* ---------------- MOVIE DETAIL, SHOWTIMES, SEATS, SNACKS & PROMOS ---------------- */
async function loadSnacks() {
    try {
        state.snacks = await api('/api/v1/snacks');
    } catch {}
}

async function openMovieBooking(movieId) {
    try {
        const movie = await api(`/api/v1/movies/${movieId}`);
        state.selectedMovie = movie;
        state.selectedDate = '';
        state.selectedShowtimeId = null;
        state.activeBooking = null;
        state.selectedSeatIds.clear();
        state.selectedSnacks.clear();
        state.promoInput = '';
        state.promoPreview = null;
        stopCountdown();

        document.getElementById('showtime-format-filter').value = '';
        document.getElementById('seat-picker-section').classList.add('hidden');
        document.getElementById('snacks-panel').classList.add('hidden');
        document.getElementById('showtimes-wrapper').classList.toggle('hidden', movie.comingSoon);

        document.getElementById('selected-movie-banner').innerHTML = `
            <div>
                <h2>${escapeHtml(movie.title)}</h2>
                <div class="movie-meta">
                    <span>${escapeHtml(movie.certification)}</span>
                    <span>•</span>
                    <span>${escapeHtml(movie.genre)}</span>
                    <span>•</span>
                    <span>${escapeHtml(movie.language)}</span>
                    <span>•</span>
                    <span>${movie.durationMinutes} min</span>
                    <span>•</span>
                    <span>★ ${Number(movie.rating).toFixed(1)} (${movie.reviewCount} reviews)</span>
                </div>
                ${movie.castMembers ? `<div class="muted" style="margin-top:4px;">Cast: ${escapeHtml(movie.castMembers)}${movie.director ? ` • Dir: ${escapeHtml(movie.director)}` : ''}</div>` : ''}
                <p>${escapeHtml(movie.description)}</p>
            </div>
            <button class="btn btn-outline btn-sm" onclick="toggleWatchlist(${movie.id})">
                ${state.watchlistIds.has(movie.id) ? '♥ In Watchlist' : '♡ Watchlist'}
            </button>
        `;

        navigateTo('booking-flow');
        await Promise.all([
            movie.comingSoon ? Promise.resolve() : loadShowtimesForCurrentMovie(),
            loadMovieReviews(movieId)
        ]);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadShowtimesForCurrentMovie() {
    if (!state.selectedMovie) return;
    const params = new URLSearchParams({ movieId: state.selectedMovie.id });
    if (state.city) params.set('city', state.city);
    const fmt = document.getElementById('showtime-format-filter').value;
    if (fmt) params.set('format', fmt);

    try {
        const showtimes = await api(`/api/v1/showtimes?${params}`);
        state.showtimes = showtimes;
        renderDatePills(showtimes);
        renderShowtimesList(showtimes);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function renderDatePills(showtimes) {
    const dates = [...new Set(showtimes.map(s => s.showDateTime.slice(0, 10)))];
    const wrap = document.getElementById('date-pills');
    if (!dates.length) { wrap.innerHTML = ''; return; }
    wrap.innerHTML = `
        <button class="date-pill ${state.selectedDate === '' ? 'active' : ''}" onclick="filterShowDate('')">All Dates</button>
        ${dates.map(d => `<button class="date-pill ${state.selectedDate === d ? 'active' : ''}" onclick="filterShowDate('${d}')">${formatDate(d)}</button>`).join('')}
    `;
}

function filterShowDate(dateStr) {
    state.selectedDate = dateStr;
    renderDatePills(state.showtimes);
    renderShowtimesList(state.showtimes);
}

function renderShowtimesList(showtimes) {
    const container = document.getElementById('showtimes-list');
    const filtered = state.selectedDate
        ? showtimes.filter(s => s.showDateTime.startsWith(state.selectedDate))
        : showtimes;

    if (!filtered.length) {
        container.innerHTML = `<div class="card empty-state">No upcoming showtimes found for this selection.</div>`;
        return;
    }

    const byTheater = new Map();
    for (const st of filtered) {
        if (!byTheater.has(st.theaterId)) {
            byTheater.set(st.theaterId, {
                name: st.theaterName, city: st.city, address: st.theaterAddress, amenities: st.theaterAmenities, shows: []
            });
        }
        byTheater.get(st.theaterId).shows.push(st);
    }

    container.innerHTML = [...byTheater.values()].map(th => `
        <div class="card theater-card">
            <div class="theater-info">
                <h3>${escapeHtml(th.name)} <span class="muted">(${escapeHtml(th.city)})</span></h3>
                <div class="muted">${escapeHtml(th.address)}</div>
                ${th.amenities ? `<div class="amenities-line">${escapeHtml(th.amenities)}</div>` : ''}
            </div>
            <div class="showtime-pills">
                ${th.shows.map(s => `
                    <button class="showtime-btn ${state.selectedShowtimeId === s.id ? 'active' : ''}"
                            onclick="selectShowtime(${s.id})">
                        <span class="st-time">${formatTime(s.showDateTime)} · ${escapeHtml(s.formatLabel)}</span>
                        <span class="st-meta">${formatShortDate(s.showDateTime)} • ${escapeHtml(s.screenName)}</span>
                        <span class="st-meta">₹${Number(s.basePrice).toFixed(0)} • ${s.availableSeats} left</span>
                    </button>
                `).join('')}
            </div>
        </div>
    `).join('');
}

async function selectShowtime(showtimeId) {
    state.selectedShowtimeId = showtimeId;
    state.selectedSeatIds.clear();
    state.selectedSnacks.clear();
    state.promoInput = '';
    state.promoPreview = null;
    state.activeBooking = null;
    stopCountdown();
    document.getElementById('snacks-panel').classList.add('hidden');
    renderShowtimesList(state.showtimes);
    await refreshSeatMap();
    document.getElementById('seat-picker-section').classList.remove('hidden');
    document.getElementById('seat-picker-section').scrollIntoView({ behavior: 'smooth', block: 'start' });
}

async function refreshSeatMap() {
    if (!state.selectedShowtimeId) return;
    try {
        const seatMap = await api(`/api/v1/showtimes/${state.selectedShowtimeId}/seats`);
        state.seatMap = seatMap;
        const availIds = new Set(seatMap.seats.filter(s => s.effectiveStatus === 'AVAILABLE').map(s => s.id));
        for (const id of [...state.selectedSeatIds]) {
            if (!availIds.has(id)) state.selectedSeatIds.delete(id);
        }
        renderSeatMap(seatMap);
        renderSnacksPanel();
        renderBookingSummary();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function renderSeatMap(seatMap) {
    const st = seatMap.showtime;
    document.getElementById('seat-map-title').textContent = `${st.theaterName} — ${st.screenName} (${st.formatLabel})`;
    document.getElementById('seat-map-subtitle').textContent =
        `${formatDate(st.showDateTime)} at ${formatTime(st.showDateTime)} • ${st.availableSeats}/${st.totalSeats} seats available`;

    const rowsMap = new Map();
    for (const s of seatMap.seats) {
        if (!rowsMap.has(s.rowLabel)) rowsMap.set(s.rowLabel, []);
        rowsMap.get(s.rowLabel).push(s);
    }

    let lastTier = null;
    const html = [];
    for (const [rowLabel, seats] of rowsMap.entries()) {
        const tier = seats[0].seatType;
        if (tier !== lastTier) {
            html.push(`<div class="seat-tier-label">${tier} — ₹${Number(seats[0].price).toFixed(0)}</div>`);
            lastTier = tier;
        }
        const mid = Math.floor(seats.length / 2);
        const cells = seats.map((seat, idx) => {
            const isSelected = state.selectedSeatIds.has(seat.id);
            let statusClass = seat.effectiveStatus.toLowerCase();
            if (isSelected) statusClass = 'selected';
            const disabled = seat.effectiveStatus !== 'AVAILABLE' || state.activeBooking !== null;
            const aisle = idx === mid ? '<span class="seat-aisle"></span>' : '';
            return `${aisle}<button class="seat-btn ${statusClass}"
                title="${seat.seatCode} (${seat.seatType}) - ₹${seat.price}"
                ${disabled ? 'disabled' : ''}
                onclick="toggleSeat(${seat.id})">${seat.seatNumber}</button>`;
        }).join('');
        html.push(`<div class="seat-row"><span class="row-label">${escapeHtml(rowLabel)}</span>${cells}</div>`);
    }
    document.getElementById('seat-grid').innerHTML = html.join('');
}

function toggleSeat(seatId) {
    if (state.activeBooking) return;
    if (state.selectedSeatIds.has(seatId)) {
        state.selectedSeatIds.delete(seatId);
    } else {
        if (state.selectedSeatIds.size >= 10) {
            showToast('Maximum 10 seats allowed per booking.', 'error');
            return;
        }
        state.selectedSeatIds.add(seatId);
    }
    renderSeatMap(state.seatMap);
    renderBookingSummary();
}

function renderSnacksPanel() {
    const panel = document.getElementById('snacks-panel');
    if (!state.activeBooking || state.activeBooking.status !== 'PENDING' || !state.snacks.length) {
        panel.classList.add('hidden');
        return;
    }
    panel.classList.remove('hidden');
    document.getElementById('snacks-grid').innerHTML = state.snacks.map(sn => {
        const qty = state.selectedSnacks.get(sn.id) || 0;
        return `
            <div class="snack-card">
                <div>
                    <div class="snack-head">
                        <strong><span class="veg-dot ${sn.vegetarian ? '' : 'nonveg'}"></span>${escapeHtml(sn.name)}</strong>
                        <strong>₹${Number(sn.price).toFixed(0)}</strong>
                    </div>
                    <div class="muted" style="font-size:0.78rem;margin-top:3px;">${escapeHtml(sn.description || sn.category)}</div>
                </div>
                <div class="snack-qty">
                    <button class="btn btn-outline btn-sm" onclick="changeSnackQty(${sn.id}, -1)">−</button>
                    <strong>${qty}</strong>
                    <button class="btn btn-outline btn-sm" onclick="changeSnackQty(${sn.id}, 1)">+</button>
                </div>
            </div>
        `;
    }).join('');
}

async function changeSnackQty(snackId, delta) {
    if (!state.activeBooking || state.activeBooking.status !== 'PENDING') return;
    const next = Math.max(0, Math.min(10, (state.selectedSnacks.get(snackId) || 0) + delta));
    if (next === 0) state.selectedSnacks.delete(snackId);
    else state.selectedSnacks.set(snackId, next);

    const snacksPayload = [...state.selectedSnacks.entries()].map(([snackItemId, quantity]) => ({ snackItemId, quantity }));
    try {
        state.activeBooking = await api(`/api/v1/bookings/${state.activeBooking.id}/snacks`, {
            method: 'POST',
            body: JSON.stringify({ snacks: snacksPayload })
        });
        if (state.promoPreview?.valid && state.promoInput) {
            await validatePromoCode(true);
        }
        renderSnacksPanel();
        renderBookingSummary();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function validatePromoCode(silent = false) {
    if (!state.activeBooking) return;
    const codeEl = document.getElementById('promo-input');
    const code = (codeEl ? codeEl.value : state.promoInput).trim().toUpperCase();
    state.promoInput = code;
    if (!code) {
        state.promoPreview = null;
        renderBookingSummary();
        return;
    }

    const grossOrder = Number(state.activeBooking.subtotalAmount) + Number(state.activeBooking.snacksAmount || 0);
    try {
        const res = await api('/api/v1/offers/validate', {
            method: 'POST',
            body: JSON.stringify({ code, orderSubtotal: grossOrder })
        });
        state.promoPreview = res;
        if (!silent) showToast(res.message, res.valid ? 'success' : 'error');
        renderBookingSummary();
    } catch (err) {
        state.promoPreview = { valid: false, code, message: err.message, discountAmount: 0 };
        renderBookingSummary();
    }
}

function renderBookingSummary() {
    const body = document.getElementById('booking-summary-body');

    if (state.activeBooking) {
        const b = state.activeBooking;
        if (b.status === 'CONFIRMED') {
            body.innerHTML = `
                <div class="status-badge status-CONFIRMED">CONFIRMED M-TICKET</div>
                <div class="summary-lines">
                    <div class="summary-line"><span>Booking Ref</span><strong>${escapeHtml(b.bookingReference)}</strong></div>
                    <div class="summary-line"><span>Seats</span><strong>${b.seats.map(s => s.seatCode).join(', ')}</strong></div>
                    ${Number(b.snacksAmount) > 0 ? `<div class="summary-line"><span>Snacks</span><span>₹${Number(b.snacksAmount).toFixed(2)}</span></div>` : ''}
                    ${Number(b.discountAmount) > 0 ? `<div class="summary-line discount-line"><span>Promo (${escapeHtml(b.appliedPromoCode)})</span><span>−₹${Number(b.discountAmount).toFixed(2)}</span></div>` : ''}
                    <div class="summary-line"><span>Transaction</span><span>${escapeHtml(b.payment?.transactionId || '-')}</span></div>
                    <div class="summary-line summary-total"><span>Total Paid</span><span>₹${Number(b.totalAmount).toFixed(2)}</span></div>
                </div>
                <div class="form-stack">
                    <button class="btn btn-outline btn-block" onclick='openMTicketModal(${JSON.stringify(b)})'>View Digital M-Ticket</button>
                    <button class="btn btn-primary btn-block" onclick="navigateTo('bookings')">Go to My Bookings</button>
                </div>
            `;
            return;
        }

        const snacksTotal = Number(b.snacksAmount || 0);
        const discount = state.promoPreview?.valid ? Number(state.promoPreview.discountAmount) : 0;
        const ticketSub = Number(b.subtotalAmount);
        const fee = Number(b.convenienceFee);
        const gst = Number(b.gstAmount || 0);
        const finalPayable = Math.max(0, ticketSub + snacksTotal - discount) + fee + gst;
        const walletBal = Number(state.user?.walletBalance || 0).toFixed(0);

        body.innerHTML = `
            <div class="countdown-box">
                <span>Hold: ${escapeHtml(b.bookingReference)}</span>
                <span id="lock-countdown">--:--</span>
            </div>
            <div class="seat-chips">
                ${b.seats.map(s => `<span class="seat-chip">${escapeHtml(s.seatCode)} · ₹${Number(s.price).toFixed(0)}</span>`).join('')}
            </div>

            <div class="summary-lines">
                <div class="summary-line"><span>Tickets (${b.seats.length})</span><span>₹${ticketSub.toFixed(2)}</span></div>
                ${snacksTotal > 0 ? `<div class="summary-line"><span>Snacks &amp; Beverages</span><span>₹${snacksTotal.toFixed(2)}</span></div>` : ''}
                ${discount > 0 ? `<div class="summary-line discount-line"><span>Promo (${escapeHtml(state.promoPreview.code)})</span><span>−₹${discount.toFixed(2)}</span></div>` : ''}
                <div class="summary-line"><span>Convenience Fee (5%)</span><span>₹${fee.toFixed(2)}</span></div>
                <div class="summary-line"><span>GST (18% on fee)</span><span>₹${gst.toFixed(2)}</span></div>
                <div class="summary-line summary-total"><span>Total Payable</span><span>₹${finalPayable.toFixed(2)}</span></div>
            </div>

            <div class="promo-row">
                <input id="promo-input" class="input-control" placeholder="Promo code (e.g. BMSFIRST)"
                       value="${escapeHtml(state.promoInput)}">
                <button type="button" class="btn btn-outline btn-sm" onclick="validatePromoCode()">Apply</button>
            </div>
            ${state.promoPreview ? `<div class="promo-feedback ${state.promoPreview.valid ? 'ok' : 'err'}">${escapeHtml(state.promoPreview.message)}</div>` : ''}

            <div class="muted">Payment Method (Wallet: ₹${walletBal})</div>
            <div class="pay-methods">
                ${['UPI', 'CARD', 'WALLET'].map(pm => `
                    <button type="button" class="pay-option ${state.paymentMethod === pm ? 'active' : ''}"
                            onclick="selectPaymentMethod('${pm}')">${pm}</button>
                `).join('')}
            </div>
            <div class="form-stack">
                <button class="btn btn-primary btn-block" onclick="confirmActiveBooking()">
                    Confirm &amp; Pay ₹${finalPayable.toFixed(2)}
                </button>
                <button class="btn btn-outline btn-block btn-sm" onclick="cancelActiveLock()">Release Lock</button>
            </div>
        `;
        startCountdown(b.expiresAt);
        return;
    }

    const selectedSeats = (state.seatMap?.seats || []).filter(s => state.selectedSeatIds.has(s.id));
    if (!selectedSeats.length) {
        body.innerHTML = `<p class="muted">Click available seats on the theater map to lock and customize your booking.</p>`;
        return;
    }

    const subtotal = selectedSeats.reduce((acc, s) => acc + Number(s.price), 0);
    const fee = Math.round(subtotal * 0.05 * 100) / 100;
    const gst = Math.round(fee * 0.18 * 100) / 100;
    const total = subtotal + fee + gst;

    body.innerHTML = `
        <div class="seat-chips">
            ${selectedSeats.map(s => `<span class="seat-chip">${escapeHtml(s.seatCode)} · ₹${Number(s.price).toFixed(0)}</span>`).join('')}
        </div>
        <div class="summary-lines">
            <div class="summary-line"><span>Seats (${selectedSeats.length})</span><span>₹${subtotal.toFixed(2)}</span></div>
            <div class="summary-line"><span>Convenience Fee (5%)</span><span>₹${fee.toFixed(2)}</span></div>
            <div class="summary-line"><span>GST (18% on fee)</span><span>₹${gst.toFixed(2)}</span></div>
            <div class="summary-line summary-total"><span>Total</span><span>₹${total.toFixed(2)}</span></div>
        </div>
        <button class="btn btn-primary btn-block" onclick="lockSelectedSeats()">Lock Seats &amp; Add Snacks</button>
    `;
}

function selectPaymentMethod(pm) {
    state.paymentMethod = pm;
    renderBookingSummary();
}

async function lockSelectedSeats() {
    if (!state.user) {
        openAuthModal('login');
        showToast('Please sign in to lock seats.', 'error');
        return;
    }
    try {
        const booking = await api('/api/v1/bookings/lock', {
            method: 'POST',
            body: JSON.stringify({
                showtimeId: state.selectedShowtimeId,
                showSeatIds: [...state.selectedSeatIds]
            })
        });
        state.activeBooking = booking;
        state.selectedSeatIds.clear();
        showToast('Seats locked for 5 minutes! Add snacks or promo code and pay.', 'success');
        await refreshSeatMap();
    } catch (err) {
        showToast(err.message, 'error');
        await refreshSeatMap();
    }
}

async function confirmActiveBooking() {
    if (!state.activeBooking) return;
    const promoCode = state.promoPreview?.valid ? state.promoPreview.code : null;
    try {
        const confirmed = await api(`/api/v1/bookings/${state.activeBooking.id}/confirm`, {
            method: 'POST',
            body: JSON.stringify({
                paymentMethod: state.paymentMethod,
                promoCode,
                snacks: null
            })
        });
        stopCountdown();
        state.activeBooking = confirmed;
        await refreshCurrentUser();
        renderAuthArea();
        showToast(`Booking ${confirmed.bookingReference} confirmed! Email & SMS sent.`, 'success');
        await refreshSeatMap();
        await loadShowtimesForCurrentMovie();
    } catch (err) {
        showToast(err.message, 'error');
        if (err.message.toLowerCase().includes('expired')) {
            state.activeBooking = null;
            stopCountdown();
            await refreshSeatMap();
        }
    }
}

async function cancelActiveLock() {
    if (!state.activeBooking) return;
    try {
        await api(`/api/v1/bookings/${state.activeBooking.id}/cancel`, { method: 'POST' });
        stopCountdown();
        state.activeBooking = null;
        showToast('Seat lock released.');
        await refreshSeatMap();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function startCountdown(expiresAtIso) {
    stopCountdown();
    if (!expiresAtIso) return;
    const expiryMs = new Date(expiresAtIso).getTime();
    const tick = () => {
        const el = document.getElementById('lock-countdown');
        if (!el) return;
        const diffSec = Math.max(0, Math.floor((expiryMs - Date.now()) / 1000));
        el.textContent = `${String(Math.floor(diffSec / 60)).padStart(2, '0')}:${String(diffSec % 60).padStart(2, '0')}`;
        if (diffSec <= 0) {
            stopCountdown();
            state.activeBooking = null;
            showToast('Seat lock expired.', 'error');
            refreshSeatMap();
        }
    };
    tick();
    state.countdownTimer = setInterval(tick, 1000);
}

function stopCountdown() {
    if (state.countdownTimer) {
        clearInterval(state.countdownTimer);
        state.countdownTimer = null;
    }
}

/* ---------------- REVIEWS ---------------- */
async function loadMovieReviews(movieId) {
    try {
        const reviews = await api(`/api/v1/movies/${movieId}/reviews`);
        const list = document.getElementById('reviews-list');
        if (!reviews.length) {
            list.innerHTML = `<div class="muted">No user reviews yet. Be the first to review!</div>`;
            return;
        }
        list.innerHTML = reviews.map(r => `
            <div class="review-item">
                <div class="review-head">
                    <strong>${escapeHtml(r.userName)}</strong>
                    <span class="badge-pill badge-rating">★ ${r.rating}/10</span>
                </div>
                <div class="muted">${escapeHtml(r.comment || 'Rated without comment.')}</div>
            </div>
        `).join('');
    } catch {}
}

async function handleSubmitReview(e) {
    e.preventDefault();
    if (!state.user) {
        openAuthModal('login');
        showToast('Please sign in to post a review.', 'error');
        return;
    }
    try {
        await api(`/api/v1/movies/${state.selectedMovie.id}/reviews`, {
            method: 'POST',
            body: JSON.stringify({
                rating: Number(document.getElementById('review-rating').value),
                comment: document.getElementById('review-comment').value
            })
        });
        document.getElementById('review-comment').value = '';
        showToast('Review posted!', 'success');
        await loadMovieReviews(state.selectedMovie.id);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

/* ---------------- LIVE EVENTS ---------------- */
function setEventCategory(cat) {
    state.eventCategory = cat;
    document.querySelectorAll('#event-cat-pills .date-pill').forEach(btn => {
        const label = btn.textContent.toUpperCase();
        const match = (!cat && label === 'ALL') || (cat && label.startsWith(cat));
        btn.classList.toggle('active', match);
    });
    loadEvents();
}

function debouncedLoadEvents() {
    clearTimeout(eventDebounce);
    eventDebounce = setTimeout(loadEvents, 250);
}

async function loadEvents() {
    const params = new URLSearchParams();
    if (state.city) params.set('city', state.city);
    if (state.eventCategory) params.set('category', state.eventCategory);
    const search = document.getElementById('event-search')?.value.trim();
    if (search) params.set('search', search);

    try {
        const events = await api(`/api/v1/events?${params}`);
        state.events = events;
        const grid = document.getElementById('events-grid');
        if (!events.length) {
            grid.innerHTML = `<div class="card empty-state">No upcoming events match your filter.</div>`;
            return;
        }
        grid.innerHTML = events.map(ev => `
            <article class="card movie-card">
                <div class="movie-poster" style="background: ${POSTER_GRADIENTS[(ev.id + 2) % POSTER_GRADIENTS.length]}">
                    <div class="poster-badges">
                        <span class="badge-pill badge-dark">${escapeHtml(ev.category)}</span>
                        <span class="badge-pill badge-rating">From ₹${Number(ev.startingPrice).toFixed(0)}</span>
                    </div>
                    <div>
                        <div class="poster-genre">${escapeHtml(ev.city)} • ${escapeHtml(ev.artistOrHost)}</div>
                        <div class="poster-title">${escapeHtml(ev.title)}</div>
                    </div>
                </div>
                <div class="movie-body">
                    <div class="movie-meta">
                        <span>${formatDate(ev.eventDateTime)} ${formatTime(ev.eventDateTime)}</span>
                        <span>•</span>
                        <span>${escapeHtml(ev.venue)}</span>
                    </div>
                    <p class="movie-desc">${escapeHtml(ev.description)}</p>
                    <button class="btn btn-primary btn-block" onclick="openEventModal(${ev.id})">Book Pass</button>
                </div>
            </article>
        `).join('');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function openEventModal(eventId) {
    const ev = state.events.find(e => e.id === eventId);
    if (!ev) return;
    document.getElementById('event-modal-title').textContent = ev.title;
    const walletBal = Number(state.user?.walletBalance || 0).toFixed(0);
    document.getElementById('event-modal-body').innerHTML = `
        <p class="muted">${escapeHtml(ev.venue)}, ${escapeHtml(ev.city)} • ${formatDate(ev.eventDateTime)} ${formatTime(ev.eventDateTime)}</p>
        <form class="form-stack" onsubmit="handleBookEvent(event)">
            <div class="field">
                <label for="ev-tier">Select Ticket Tier</label>
                <select id="ev-tier" class="select-control" required>
                    ${ev.tiers.map(t => `<option value="${t.id}">${escapeHtml(t.name)} — ₹${Number(t.price).toFixed(0)} (${t.availableCapacity} left)</option>`).join('')}
                </select>
            </div>
            <div class="form-row-2">
                <div class="field">
                    <label for="ev-qty">Quantity (1–10)</label>
                    <input id="ev-qty" type="number" min="1" max="10" value="1" class="input-control" required>
                </div>
                <div class="field">
                    <label for="ev-pay">Payment (Wallet: ₹${walletBal})</label>
                    <select id="ev-pay" class="select-control">
                        <option value="UPI">UPI</option>
                        <option value="CARD">Card</option>
                        <option value="WALLET">Wallet</option>
                    </select>
                </div>
            </div>
            <button type="submit" class="btn btn-primary btn-block">Confirm &amp; Pay</button>
        </form>
    `;
    document.getElementById('event-modal').classList.remove('hidden');
}

function closeEventModal() {
    document.getElementById('event-modal').classList.add('hidden');
}

async function handleBookEvent(e) {
    e.preventDefault();
    if (!state.user) {
        closeEventModal();
        openAuthModal('login');
        showToast('Please sign in to book event tickets.', 'error');
        return;
    }
    try {
        const res = await api('/api/v1/events/book', {
            method: 'POST',
            body: JSON.stringify({
                tierId: Number(document.getElementById('ev-tier').value),
                quantity: Number(document.getElementById('ev-qty').value),
                paymentMethod: document.getElementById('ev-pay').value
            })
        });
        closeEventModal();
        await refreshCurrentUser();
        renderAuthArea();
        showToast(`Event pass ${res.bookingReference} confirmed!`, 'success');
        loadEvents();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

/* ---------------- OFFERS ---------------- */
async function loadOffers() {
    try {
        const offers = await api('/api/v1/offers');
        const grid = document.getElementById('offers-grid');
        if (!offers.length) {
            grid.innerHTML = `<div class="card empty-state">No active offers available right now.</div>`;
            return;
        }
        grid.innerHTML = offers.map(o => `
            <div class="card offer-card">
                <div>
                    <div style="display:flex;justify-content:space-between;align-items:center;gap:8px;margin-bottom:8px;">
                        <span class="promo-code-pill">${escapeHtml(o.code)}</span>
                        <span class="muted">Min ₹${Number(o.minOrderAmount).toFixed(0)}</span>
                    </div>
                    <h3 style="margin:0 0 4px;">${escapeHtml(o.title)}</h3>
                    <p class="muted" style="margin:0;">${escapeHtml(o.description || '')}</p>
                </div>
                <button class="btn btn-outline btn-sm" onclick="copyPromo('${escapeHtml(o.code)}')">Copy Code</button>
            </div>
        `).join('');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

function copyPromo(code) {
    navigator.clipboard?.writeText(code);
    state.promoInput = code;
    showToast(`Copied promo code ${code}!`, 'success');
}

/* ---------------- ACCOUNT: BOOKINGS, WALLET & NOTIFICATIONS ---------------- */
async function loadAccountDashboard() {
    await Promise.all([loadWallet(), loadMyBookings(), loadMyEventBookings(), loadNotifications()]);
}

function switchAccountTab(tab) {
    state.accountTab = tab;
    document.getElementById('acct-tab-movies').classList.toggle('active', tab === 'movies');
    document.getElementById('acct-tab-events').classList.toggle('active', tab === 'events');
    document.getElementById('acct-tab-notifs').classList.toggle('active', tab === 'notifs');

    document.getElementById('bookings-list').classList.toggle('hidden', tab !== 'movies');
    document.getElementById('event-bookings-list').classList.toggle('hidden', tab !== 'events');
    document.getElementById('notifications-list').classList.toggle('hidden', tab !== 'notifs');
}

async function loadWallet() {
    try {
        const w = await api('/api/v1/wallet');
        if (state.user) {
            state.user.walletBalance = w.balance;
            renderAuthArea();
        }
        document.getElementById('wallet-card').innerHTML = `
            <div>
                <div class="muted">CineBook Wallet Balance</div>
                <div class="wallet-balance">₹${Number(w.balance).toFixed(2)}</div>
                <div class="muted" style="font-size:0.78rem;">Recent: ${w.transactions.slice(0, 2).map(t => `${t.type} ₹${t.amount}`).join(' · ') || 'No transactions yet'}</div>
            </div>
            <form class="wallet-topup-form" onsubmit="handleWalletTopUp(event)">
                <input id="topup-amt" type="number" min="10" max="50000" value="500" class="input-control" style="width:120px;" required>
                <button type="submit" class="btn btn-primary btn-sm">+ Add Money</button>
            </form>
        `;
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleWalletTopUp(e) {
    e.preventDefault();
    try {
        await api('/api/v1/wallet/topup', {
            method: 'POST',
            body: JSON.stringify({ amount: Number(document.getElementById('topup-amt').value) })
        });
        showToast('Wallet topped up!', 'success');
        await loadWallet();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadMyBookings() {
    try {
        const bookings = await api('/api/v1/bookings/my');
        const list = document.getElementById('bookings-list');
        if (!bookings.length) {
            list.innerHTML = `<div class="card empty-state">No movie bookings yet.</div>`;
            return;
        }
        list.innerHTML = bookings.map(b => {
            const canCancel = b.status === 'CONFIRMED' || b.status === 'PENDING';
            const canConfirm = b.status === 'PENDING';
            return `
                <div class="card booking-card">
                    <div>
                        <div style="display:flex;align-items:center;gap:10px;margin-bottom:4px;">
                            <span class="booking-ref">${escapeHtml(b.bookingReference)}</span>
                            <span class="status-badge status-${b.status}">${b.status}</span>
                        </div>
                        <h3 style="margin:0 0 4px;">${escapeHtml(b.movieTitle)} (${escapeHtml(b.showFormat)})</h3>
                        <div class="muted">${escapeHtml(b.theaterName)} (${escapeHtml(b.city)}) • ${escapeHtml(b.screenName)} • ${formatDate(b.showDateTime)} ${formatTime(b.showDateTime)}</div>
                        <div class="seat-chips" style="margin-top:8px;">
                            ${b.seats.map(s => `<span class="seat-chip">${escapeHtml(s.seatCode)}</span>`).join('')}
                            ${b.snacks?.map(sn => `<span class="seat-chip">${sn.quantity}x ${escapeHtml(sn.name)}</span>`).join('') || ''}
                            ${Number(b.discountAmount) > 0 ? `<span class="seat-chip" style="color:var(--emerald);">Saved ₹${Number(b.discountAmount).toFixed(0)}</span>` : ''}
                        </div>
                        ${b.refundAmount && Number(b.refundAmount) > 0 ? `<div class="muted" style="color:var(--emerald);margin-top:4px;">Refund processed: ₹${Number(b.refundAmount).toFixed(2)}</div>` : ''}
                    </div>
                    <div style="text-align:right;display:flex;flex-direction:column;gap:8px;align-items:flex-end;">
                        <div style="font-size:1.15rem;font-weight:800;">₹${Number(b.totalAmount).toFixed(2)}</div>
                        <div style="display:flex;gap:8px;flex-wrap:wrap;">
                            ${b.status === 'CONFIRMED' ? `<button class="btn btn-outline btn-sm" onclick='openMTicketModal(${JSON.stringify(b)})'>M-Ticket</button>` : ''}
                            ${canConfirm ? `<button class="btn btn-primary btn-sm" onclick="payPendingBooking(${b.id})">Confirm &amp; Pay</button>` : ''}
                            ${canCancel ? `<button class="btn btn-danger-soft btn-sm" onclick="cancelBooking(${b.id})">Cancel</button>` : ''}
                        </div>
                    </div>
                </div>
            `;
        }).join('');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function loadMyEventBookings() {
    try {
        const list = await api('/api/v1/events/bookings/my');
        const el = document.getElementById('event-bookings-list');
        if (!list.length) {
            el.innerHTML = `<div class="card empty-state">No event passes booked yet.</div>`;
            return;
        }
        el.innerHTML = list.map(eb => `
            <div class="card booking-card">
                <div>
                    <div style="display:flex;align-items:center;gap:10px;margin-bottom:4px;">
                        <span class="booking-ref">${escapeHtml(eb.bookingReference)}</span>
                        <span class="status-badge status-${eb.status}">${eb.status}</span>
                    </div>
                    <h3 style="margin:0 0 4px;">${escapeHtml(eb.eventTitle)}</h3>
                    <div class="muted">${escapeHtml(eb.venue)}, ${escapeHtml(eb.city)} • ${formatDate(eb.eventDateTime)} ${formatTime(eb.eventDateTime)}</div>
                    <div class="seat-chips" style="margin-top:8px;">
                        <span class="seat-chip">${eb.quantity}x ${escapeHtml(eb.tierName)}</span>
                        <span class="muted" style="align-self:center;">TXN: ${escapeHtml(eb.transactionId)}</span>
                    </div>
                </div>
                <div style="text-align:right;display:flex;flex-direction:column;gap:8px;align-items:flex-end;">
                    <div style="font-size:1.15rem;font-weight:800;">₹${Number(eb.totalAmount).toFixed(2)}</div>
                    ${eb.status === 'CONFIRMED' ? `<button class="btn btn-danger-soft btn-sm" onclick="cancelEventBooking(${eb.id})">Cancel Pass</button>` : ''}
                </div>
            </div>
        `).join('');
    } catch {}
}

async function loadNotifications() {
    try {
        const logs = await api('/api/v1/wallet/notifications');
        const el = document.getElementById('notifications-list');
        if (!logs.length) {
            el.innerHTML = `<div class="card empty-state">No email or SMS notifications dispatched yet.</div>`;
            return;
        }
        el.innerHTML = logs.map(n => `
            <div class="card booking-card">
                <div>
                    <div style="display:flex;align-items:center;gap:8px;margin-bottom:4px;">
                        <span class="status-badge status-CONFIRMED">${n.channel}</span>
                        <strong>${escapeHtml(n.subject)}</strong>
                    </div>
                    <div class="muted">${escapeHtml(n.message)}</div>
                </div>
                <div class="muted">${formatDate(n.sentAt)} ${formatTime(n.sentAt)}</div>
            </div>
        `).join('');
    } catch {}
}

function openMTicketModal(b) {
    document.getElementById('ticket-modal-body').innerHTML = `
        <div class="mticket-stub">
            <div style="display:flex;justify-content:space-between;align-items:center;">
                <span class="booking-ref">${escapeHtml(b.bookingReference)}</span>
                <span class="status-badge status-CONFIRMED">${escapeHtml(b.showFormat)}</span>
            </div>
            <h3 style="margin:8px 0 4px;">${escapeHtml(b.movieTitle)}</h3>
            <div class="muted">${escapeHtml(b.theaterName)}, ${escapeHtml(b.city)} • ${escapeHtml(b.screenName)}</div>
            <div class="muted">${formatDate(b.showDateTime)} at ${formatTime(b.showDateTime)}</div>
            <div class="seat-chips" style="margin-top:10px;">
                ${b.seats.map(s => `<span class="seat-chip">${escapeHtml(s.seatCode)}</span>`).join('')}
            </div>
            <div class="qr-box">
                <div>
                    <div style="font-family:monospace;font-size:0.72rem;font-weight:800;letter-spacing:1px;">[ QR M-TICKET ]</div>
                    <div style="font-family:monospace;font-size:0.64rem;word-break:break-all;margin-top:6px;color:#475569;">${escapeHtml(b.mTicketQrPayload || b.bookingReference)}</div>
                </div>
            </div>
            <div class="muted" style="text-align:center;font-size:0.76rem;">Scan this M-Ticket at the cinema entrance</div>
        </div>
    `;
    document.getElementById('ticket-modal').classList.remove('hidden');
}

function closeTicketModal() {
    document.getElementById('ticket-modal').classList.add('hidden');
}

async function payPendingBooking(bookingId) {
    try {
        const res = await api(`/api/v1/bookings/${bookingId}/confirm`, {
            method: 'POST',
            body: JSON.stringify({ paymentMethod: 'UPI' })
        });
        showToast(`Booking ${res.bookingReference} confirmed!`, 'success');
        loadAccountDashboard();
    } catch (err) {
        showToast(err.message, 'error');
        loadAccountDashboard();
    }
}

async function cancelBooking(bookingId) {
    try {
        const res = await api(`/api/v1/bookings/${bookingId}/cancel`, { method: 'POST' });
        showToast(`Booking ${res.bookingReference} cancelled.`, 'success');
        loadAccountDashboard();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function cancelEventBooking(bookingId) {
    try {
        const res = await api(`/api/v1/events/bookings/${bookingId}/cancel`, { method: 'POST' });
        showToast(`Event booking ${res.bookingReference} cancelled.`, 'success');
        loadAccountDashboard();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

/* ---------------- ADMIN STUDIO ---------------- */
async function loadAdminDashboard() {
    try {
        const [stats, moviesPage, screens, showtimes] = await Promise.all([
            api('/api/v1/admin/stats'),
            api('/api/v1/movies?size=50'),
            api('/api/v1/theaters/screens'),
            api('/api/v1/admin/showtimes')
        ]);

        document.getElementById('admin-stats-grid').innerHTML = `
            <div class="card stat-card"><div class="stat-label">Movie Revenue</div><div class="stat-value">₹${Number(stats.totalRevenue).toFixed(0)}</div></div>
            <div class="card stat-card"><div class="stat-label">Event Revenue</div><div class="stat-value">₹${Number(stats.eventRevenue).toFixed(0)}</div></div>
            <div class="card stat-card"><div class="stat-label">Confirmed Bookings</div><div class="stat-value">${stats.confirmedBookings + stats.confirmedEventBookings}</div></div>
            <div class="card stat-card"><div class="stat-label">Active Movies / Events</div><div class="stat-value">${stats.activeMovies} / ${stats.activeEvents}</div></div>
            <div class="card stat-card"><div class="stat-label">Seat Occupancy</div><div class="stat-value">${stats.occupancyPercentage}%</div></div>
        `;

        document.getElementById('st-movie').innerHTML = moviesPage.content
            .map(m => `<option value="${m.id}">${escapeHtml(m.title)} (${escapeHtml(m.language)})</option>`).join('');
        document.getElementById('st-screen').innerHTML = screens
            .map(s => `<option value="${s.id}">${escapeHtml(s.city)} — ${escapeHtml(s.theaterName)} (${escapeHtml(s.name)})</option>`).join('');

        document.getElementById('admin-showtimes-tbody').innerHTML = showtimes.map(st => `
            <tr>
                <td><strong>${escapeHtml(st.movieTitle)}</strong></td>
                <td>${escapeHtml(st.theaterName)} (${escapeHtml(st.screenName)})</td>
                <td>${escapeHtml(st.formatLabel)}</td>
                <td>${formatDate(st.showDateTime)} ${formatTime(st.showDateTime)}</td>
                <td>₹${Number(st.basePrice).toFixed(0)}</td>
                <td>${st.availableSeats} / ${st.totalSeats}</td>
                <td><span class="status-badge ${st.status === 'SCHEDULED' ? 'status-CONFIRMED' : 'status-CANCELLED'}">${st.status}</span></td>
                <td>${st.status === 'SCHEDULED' ? `<button class="btn btn-danger-soft btn-sm" onclick="adminCancelShowtime(${st.id})">Cancel</button>` : '—'}</td>
            </tr>
        `).join('');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleCreateMovie(e) {
    e.preventDefault();
    try {
        await api('/api/v1/admin/movies', {
            method: 'POST',
            body: JSON.stringify({
                title: document.getElementById('m-title').value,
                genre: document.getElementById('m-genre').value,
                language: document.getElementById('m-language').value,
                durationMinutes: Number(document.getElementById('m-duration').value),
                certification: document.getElementById('m-cert').value,
                formats: document.getElementById('m-formats').value,
                releaseDate: document.getElementById('m-release').value,
                rating: Number(document.getElementById('m-rating').value),
                castMembers: document.getElementById('m-cast').value,
                director: document.getElementById('m-director').value,
                description: document.getElementById('m-desc').value,
                comingSoon: false,
                active: true
            })
        });
        e.target.reset();
        initAdminDefaultDates();
        showToast('Movie added to catalog!', 'success');
        await Promise.all([loadAdminDashboard(), loadFilters(), loadMovies()]);
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleCreateShowtime(e) {
    e.preventDefault();
    try {
        await api('/api/v1/admin/showtimes', {
            method: 'POST',
            body: JSON.stringify({
                movieId: Number(document.getElementById('st-movie').value),
                screenId: Number(document.getElementById('st-screen').value),
                showDateTime: document.getElementById('st-datetime').value,
                format: document.getElementById('st-format').value,
                basePrice: Number(document.getElementById('st-price').value)
            })
        });
        showToast('Showtime scheduled!', 'success');
        await loadAdminDashboard();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function handleCreatePromo(e) {
    e.preventDefault();
    try {
        const now = new Date();
        const nextMonth = new Date(now.getTime() + 30 * 86400000);
        await api('/api/v1/admin/offers', {
            method: 'POST',
            body: JSON.stringify({
                code: document.getElementById('p-code').value,
                title: document.getElementById('p-title').value,
                description: 'Created from Admin Studio',
                discountType: document.getElementById('p-type').value,
                discountValue: Number(document.getElementById('p-value').value),
                minOrderAmount: Number(document.getElementById('p-min').value || 0),
                validFrom: now.toISOString().slice(0, 19),
                validUntil: nextMonth.toISOString().slice(0, 19),
                usageLimit: 500
            })
        });
        e.target.reset();
        showToast('Promo code created!', 'success');
    } catch (err) {
        showToast(err.message, 'error');
    }
}

async function adminCancelShowtime(id) {
    try {
        await api(`/api/v1/admin/showtimes/${id}/cancel`, { method: 'POST' });
        showToast('Showtime cancelled.');
        await loadAdminDashboard();
    } catch (err) {
        showToast(err.message, 'error');
    }
}

/* ---------------- HELPERS ---------------- */
function showToast(message, type = 'info') {
    const container = document.getElementById('toast-container');
    const el = document.createElement('div');
    el.className = `toast ${type}`;
    el.textContent = message;
    container.appendChild(el);
    setTimeout(() => el.remove(), 3800);
}

function escapeHtml(str) {
    if (str == null) return '';
    return String(str)
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;')
        .replace(/"/g, '&quot;')
        .replace(/'/g, '&#39;');
}

function formatDate(val) {
    if (!val) return '';
    const d = new Date(val.length === 10 ? `${val}T00:00:00` : val);
    return d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
}

function formatShortDate(val) {
    const d = new Date(val);
    return d.toLocaleDateString(undefined, { day: 'numeric', month: 'short' });
}

function formatTime(val) {
    const d = new Date(val);
    return d.toLocaleTimeString(undefined, { hour: '2-digit', minute: '2-digit' });
}
