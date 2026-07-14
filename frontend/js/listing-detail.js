/* ==========================================================================
   HomieMatch AI - Listing detail page
   ========================================================================== */

renderTopbar('listings');

const listingId = new URLSearchParams(window.location.search).get('id');
const root = document.getElementById('detail-root');

async function load() {
  if (!listingId) {
    root.innerHTML = emptyState('!', 'No listing specified', 'Go back and pick a listing to view.');
    return;
  }
  try {
    const listing = await Api.get('/listings/' + listingId);
    document.getElementById('crumb-title').textContent = listing.title;
    document.title = listing.title + ' — HomieMatch AI';
    render(listing);
  } catch (err) {
    root.innerHTML = emptyState('!', 'Could not load this listing', err.message);
  }
}

function render(listing) {
  const auth = Auth.get();
  const isTenant = auth?.role === 'TENANT';
  const isOwnListing = auth?.userId === listing.ownerId;

  const gallery = listing.images.length
    ? `
      <img class="main-photo" id="main-photo" src="${escapeHtml(listing.images[0])}" alt="${escapeHtml(listing.title)}">
      <div class="thumb-strip">
        ${listing.images.map((src) => `<img src="${escapeHtml(src)}" data-src="${escapeHtml(src)}">`).join('')}
      </div>`
    : `<div class="thumb-placeholder" style="aspect-ratio:16/10;">No photos uploaded yet</div>`;

  const statusPill = statusPillHtml(listing.status);

  root.innerHTML = `
    <div class="detail-layout">
      <div>
        <div class="detail-gallery">${gallery}</div>
        <div style="margin-top: var(--space-5);">
          <div style="display:flex; justify-content:space-between; align-items:flex-start; gap: var(--space-3); flex-wrap: wrap;">
            <div>
              <h1 style="text-transform:none; font-size:1.6rem;">${escapeHtml(listing.title)}</h1>
              <p class="mono" style="color:var(--text-dim);">${escapeHtml(listing.area)}, ${escapeHtml(listing.city)}</p>
            </div>
            <div style="text-align:right;">
              <div class="rent" style="font-size:1.4rem;">${formatCurrency(listing.monthlyRent)}<span style="font-size:0.8rem; color:var(--text-dim);"> /mo</span></div>
              ${statusPill}
            </div>
          </div>
          <p style="margin: var(--space-4) 0; color: var(--text-dim);">${escapeHtml(listing.description)}</p>

          <dl class="spec-grid">
            <div class="spec"><dt>Security deposit</dt><dd>${formatCurrency(listing.securityDeposit)}</dd></div>
            <div class="spec"><dt>Available from</dt><dd>${formatDate(listing.availableFrom)}</dd></div>
            <div class="spec"><dt>Room type</dt><dd>${escapeHtml(listing.roomType.replaceAll('_',' '))}</dd></div>
            <div class="spec"><dt>Furnishing</dt><dd>${escapeHtml(listing.furnishingStatus.replaceAll('_',' '))}</dd></div>
            <div class="spec"><dt>Preferred tenant</dt><dd>${escapeHtml(listing.preferredTenantGender)}</dd></div>
            <div class="spec"><dt>Max occupancy</dt><dd>${listing.maxOccupancy}</dd></div>
            <div class="spec"><dt>Full address</dt><dd>${escapeHtml(listing.fullAddress)}</dd></div>
            <div class="spec"><dt>Views</dt><dd>${listing.viewCount}</dd></div>
          </dl>

          <p class="mono" style="color:var(--text-dim); font-size:0.82rem;">Listed by ${escapeHtml(listing.ownerName)}</p>
        </div>
      </div>

      <div>
        <div class="card" style="margin-bottom: var(--space-4);">
          <span class="eyebrow">Compatibility</span>
          ${renderCompatMeter(listing.compatibilityScore, listing.matchCategory, listing.compatibilityExplanation, null)}
        </div>

        ${isTenant && !isOwnListing ? `
          <div class="card" style="display:flex; flex-direction:column; gap:10px;">
            <button class="btn btn-primary btn-block" id="interest-btn" ${listing.status !== 'ACTIVE' ? 'disabled' : ''}>
              ${listing.status === 'ACTIVE' ? 'Send interest request' : 'Listing not accepting requests'}
            </button>
            <button class="btn btn-ghost btn-block" id="save-btn">Save listing</button>
          </div>` : ''}

        ${!auth ? `<div class="card"><p style="color:var(--text-dim);">Sign in as a tenant to see your personalized compatibility score and send an interest request.</p><a class="btn btn-primary btn-block" style="margin-top:10px;" href="/login.html">Sign in</a></div>` : ''}
      </div>
    </div>`;

  document.querySelectorAll('.thumb-strip img').forEach((img) => {
    img.addEventListener('click', () => {
      document.getElementById('main-photo').src = img.dataset.src;
    });
  });

  const interestBtn = document.getElementById('interest-btn');
  if (interestBtn) {
    interestBtn.addEventListener('click', async () => {
      setButtonLoading(interestBtn, true);
      try {
        await Api.post('/interests', { listingId });
        toastSuccess('Interest sent — the owner will review your compatibility score.');
        interestBtn.textContent = 'Interest sent';
        interestBtn.disabled = true;
      } catch (err) {
        toastError(err.message);
      } finally {
        setButtonLoading(interestBtn, false);
      }
    });
  }

  const saveBtn = document.getElementById('save-btn');
  if (saveBtn) {
    saveBtn.addEventListener('click', async () => {
      setButtonLoading(saveBtn, true);
      try {
        await Api.post('/search/saved/' + listingId);
        toastSuccess('Saved to your dashboard.');
        saveBtn.textContent = 'Saved';
      } catch (err) {
        toastError(err.message);
      } finally {
        setButtonLoading(saveBtn, false);
      }
    });
  }
}

load();
