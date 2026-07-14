/* ==========================================================================
   HomieMatch AI - Shared UI utilities
   ========================================================================== */

const ICON_HOUSE = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"><path d="M3 11.5 12 4l9 7.5"/><path d="M5.5 10v9a1 1 0 0 0 1 1H9v-5.5a1 1 0 0 1 1-1h4a1 1 0 0 1 1 1V20h2.5a1 1 0 0 0 1-1v-9"/></svg>';
const ICON_PIN = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 21s7-6.5 7-12a7 7 0 1 0-14 0c0 5.5 7 12 7 12Z"/><circle cx="12" cy="9" r="2.4"/></svg>';

function ensureToastRegion() {
  let region = document.getElementById('toast-region');
  if (!region) {
    region = document.createElement('div');
    region.id = 'toast-region';
    region.setAttribute('aria-live', 'polite');
    document.body.appendChild(region);
  }
  return region;
}

function toast(message, type = 'default', title = null) {
  const region = ensureToastRegion();
  const el = document.createElement('div');
  el.className = 'toast toast-' + type;
  el.innerHTML =
    (title ? `<div class="toast-title">${escapeHtml(title)}</div>` : '') +
    `<div>${escapeHtml(message)}</div>`;
  region.appendChild(el);
  setTimeout(() => el.remove(), 4200);
}

function toastError(message) { toast(message, 'error', 'Something went wrong'); }
function toastSuccess(message) { toast(message, 'success', 'Done'); }

function escapeHtml(str) {
  const div = document.createElement('div');
  div.textContent = String(str ?? '');
  return div.innerHTML;
}

function debounce(fn, wait = 350) {
  let t;
  return (...args) => {
    clearTimeout(t);
    t = setTimeout(() => fn(...args), wait);
  };
}

function confirmDialog({ title, message, confirmLabel = 'Confirm', danger = false }) {
  return new Promise((resolve) => {
    const backdrop = document.createElement('div');
    backdrop.className = 'modal-backdrop';
    backdrop.innerHTML = `
      <div class="modal" role="dialog" aria-modal="true">
        <h3>${escapeHtml(title)}</h3>
        <p>${escapeHtml(message)}</p>
        <div class="modal-actions">
          <button class="btn btn-ghost" data-action="cancel">Cancel</button>
          <button class="btn ${danger ? 'btn-danger' : 'btn-primary'}" data-action="confirm">${escapeHtml(confirmLabel)}</button>
        </div>
      </div>`;
    document.body.appendChild(backdrop);
    backdrop.addEventListener('click', (e) => {
      if (e.target === backdrop || e.target.dataset.action === 'cancel') {
        backdrop.remove();
        resolve(false);
      }
      if (e.target.dataset.action === 'confirm') {
        backdrop.remove();
        resolve(true);
      }
    });
  });
}

function setButtonLoading(button, loading) {
  if (!button) return;
  button.classList.toggle('is-loading', loading);
  button.disabled = loading;
}

function skeletonCards(count = 6) {
  return Array.from({ length: count })
    .map(() => `<div class="tag-card skeleton skeleton-card"></div>`)
    .join('');
}

function emptyState(iconText, title, message) {
  return `
    <div class="empty-state">
      <div class="empty-icon">${escapeHtml(iconText)}</div>
      <h3>${escapeHtml(title)}</h3>
      <p>${escapeHtml(message)}</p>
    </div>`;
}

function formatCurrency(amount) {
  if (amount === null || amount === undefined) return '—';
  return '₹' + Number(amount).toLocaleString('en-IN');
}

function formatDate(isoString) {
  if (!isoString) return '—';
  const d = new Date(isoString);
  return d.toLocaleDateString(undefined, { day: 'numeric', month: 'short', year: 'numeric' });
}

function timeAgo(isoString) {
  if (!isoString) return '';
  const diffMs = Date.now() - new Date(isoString).getTime();
  const mins = Math.floor(diffMs / 60000);
  if (mins < 1) return 'just now';
  if (mins < 60) return mins + 'm ago';
  const hours = Math.floor(mins / 60);
  if (hours < 24) return hours + 'h ago';
  const days = Math.floor(hours / 24);
  return days + 'd ago';
}

function matchBadgeClass(category) {
  if (!category) return 'badge-average';
  return 'badge-' + category.toLowerCase();
}

function deriveCategory(score, category) {
  if (category) return category;
  if (score === null || score === undefined) return null;
  if (score >= 85) return 'EXCELLENT';
  if (score >= 70) return 'GOOD';
  if (score >= 50) return 'AVERAGE';
  return 'POOR';
}

function statusPillHtml(status) {
  const key = String(status ?? '').toLowerCase();
  return `<span class="status-pill status-${key}">${escapeHtml(status)}</span>`;
}

function paginationControls(container, page, totalPages, onChange) {
  if (totalPages <= 1) { container.innerHTML = ''; return; }
  let html = '';
  html += `<button ${page === 0 ? 'disabled' : ''} data-page="${page - 1}">‹</button>`;
  for (let i = 0; i < totalPages; i++) {
    if (totalPages > 7 && Math.abs(i - page) > 2 && i !== 0 && i !== totalPages - 1) {
      if (i === 1 || i === totalPages - 2) html += `<span class="mono">…</span>`;
      continue;
    }
    html += `<button class="${i === page ? 'active' : ''}" data-page="${i}">${i + 1}</button>`;
  }
  html += `<button ${page >= totalPages - 1 ? 'disabled' : ''} data-page="${page + 1}">›</button>`;
  container.innerHTML = html;
  container.querySelectorAll('button[data-page]').forEach((btn) => {
    btn.addEventListener('click', () => onChange(Number(btn.dataset.page)));
  });
}

/* ---------- Signature element: the circular Match Ring ---------- */
function matchRingHtml(score, category, sizeClass = 'match-ring--md') {
  const hasScore = score !== null && score !== undefined;
  const pct = hasScore ? Math.max(0, Math.min(100, Math.round(score))) : 0;
  const r = 42;
  const c = 2 * Math.PI * r;
  const offset = c - (pct / 100) * c;
  const cat = hasScore ? (category || deriveCategory(pct, null)) : null;
  const ringClass = cat ? 'ring-' + cat.toLowerCase() : 'ring-none';
  return `
    <div class="match-ring ${sizeClass} ${ringClass}">
      <svg viewBox="0 0 100 100" aria-hidden="true">
        <circle class="ring-track" cx="50" cy="50" r="${r}"></circle>
        ${hasScore ? `<circle class="ring-fill" cx="50" cy="50" r="${r}" stroke-dasharray="${c.toFixed(1)}" stroke-dashoffset="${offset.toFixed(1)}"></circle>` : ''}
      </svg>
      <div class="ring-center">
        <span class="ring-score">${hasScore ? pct : '—'}</span>
        <span class="ring-of">/ 100</span>
      </div>
    </div>`;
}

function renderCompatMeter(score, category, explanation, engine) {
  const hasScore = score !== null && score !== undefined;
  const cat = deriveCategory(score, category);
  if (!hasScore) {
    return `
      <div class="compat-meter">
        ${matchRingHtml(null, null, 'match-ring--md')}
        <div class="compat-copy"><p class="no-score">Complete your tenant profile to see a compatibility score.</p></div>
      </div>`;
  }
  const label = cat ? cat.charAt(0) + cat.slice(1).toLowerCase() : 'Good';
  return `
    <div class="compat-meter">
      ${matchRingHtml(score, cat, 'match-ring--md')}
      <div class="compat-copy">
        <span class="badge ${matchBadgeClass(cat)}"><span class="dot"></span>${escapeHtml(label)} match</span>
        ${explanation ? `<div class="callout">${escapeHtml(explanation)}</div>` : ''}
        ${engine ? `<span class="engine-tag">Scored by ${engine === 'GEMINI' ? 'Gemini AI' : 'the rule-based fallback engine'}</span>` : ''}
      </div>
    </div>`;
}

/* ---------- Shared listing summary card (used across dashboards/search) ---------- */
function listingCardHtml(listing) {
  const hasScore = listing.compatibilityScore !== null && listing.compatibilityScore !== undefined;
  const thumb = listing.coverImage
    ? `<img class="thumb" src="${escapeHtml(listing.coverImage)}" alt="${escapeHtml(listing.title)}">`
    : `<div class="thumb-placeholder">${ICON_HOUSE}</div>`;
  const ringBadge = hasScore
    ? `<div class="ring-badge-float">${matchRingHtml(listing.compatibilityScore, deriveCategory(listing.compatibilityScore, listing.matchCategory), 'match-ring--sm')}</div>`
    : '';
  return `
    <a class="tag-card" href="/listing-detail.html?id=${listing.id}">
      <div class="media">
        ${thumb}
        ${ringBadge}
      </div>
      <div class="body">
        <h3>${escapeHtml(listing.title)}</h3>
        <div class="locale">${ICON_PIN}${escapeHtml(listing.area)}, ${escapeHtml(listing.city)}</div>
        <div class="top-row">
          <div class="rent">${formatCurrency(listing.monthlyRent)}<span class="per"> /mo</span></div>
          ${statusPillHtml(listing.status)}
        </div>
        <div class="spec-row">
          <span class="stamp">${escapeHtml(listing.roomType.replaceAll('_',' '))}</span>
          <span class="stamp">Available ${formatDate(listing.availableFrom)}</span>
        </div>
      </div>
    </a>`;
}
