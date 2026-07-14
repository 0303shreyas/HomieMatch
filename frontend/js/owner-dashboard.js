/* ==========================================================================
   HomieMatch AI - Owner dashboard (module 9)
   ========================================================================== */

const ownerAuth = requireAuth(['OWNER']);
renderTopbar('dashboard');
document.getElementById('welcome-heading').textContent = 'Welcome back, ' + ownerAuth.fullName.split(' ')[0];

function statCard(value, label) {
  return `<div class="card stat-block"><span class="stat-value">${value}</span><span class="stat-label">${escapeHtml(label)}</span></div>`;
}

function listingRowHtml(listing) {
  return `
    <tr>
      <td><a href="/listing-detail.html?id=${listing.id}">${escapeHtml(listing.title)}</a></td>
      <td>${formatCurrency(listing.monthlyRent)}</td>
      <td>${statusPillHtml(listing.status)}</td>
      <td class="mono">${listing.viewCount}</td>
      <td style="display:flex; gap:6px; flex-wrap:wrap;">
        <a class="btn btn-sm btn-ghost" href="/post-listing.html?id=${listing.id}">Edit</a>
        ${listing.status === 'ACTIVE' ? `<button class="btn btn-sm btn-good" data-fill="${listing.id}">Mark filled</button>
        <button class="btn btn-sm btn-ghost" data-archive="${listing.id}">Archive</button>` : ''}
        ${listing.status !== 'ACTIVE' ? `<button class="btn btn-sm btn-ghost" data-activate="${listing.id}">Reactivate</button>` : ''}
      </td>
    </tr>`;
}

function requestRowHtml(interest) {
  return `
    <div class="card" style="margin-bottom:10px;">
      <div style="display:flex; justify-content:space-between; flex-wrap:wrap; gap:10px; align-items:flex-start;">
        <div>
          <strong>${escapeHtml(interest.tenantName)}</strong> interested in <em>${escapeHtml(interest.listingTitle)}</em>
          <div style="margin-top:8px; max-width:320px;">${renderCompatMeter(interest.compatibilityScoreSnapshot, null, null, null)}</div>
        </div>
        <div style="display:flex; gap:8px; align-items:center;">
          ${statusPillHtml(interest.status)}
          ${interest.status === 'PENDING' ? `
            <button class="btn btn-sm btn-good" data-accept="${interest.id}">Accept</button>
            <button class="btn btn-sm btn-danger" data-reject="${interest.id}">Reject</button>` : ''}
          ${interest.status === 'ACCEPTED' ? `<a class="btn btn-sm btn-primary" href="/chat.html?interestId=${interest.id}">Message</a>` : ''}
        </div>
      </div>
    </div>`;
}

function notificationRowHtml(n) {
  return `
    <div style="padding:10px 0; border-bottom:1px solid var(--grid-line); ${n.isRead ? 'opacity:0.6;' : ''}">
      <div style="display:flex; justify-content:space-between; gap:8px;">
        <strong style="font-size:0.9rem;">${escapeHtml(n.title)}</strong>
        ${!n.isRead ? '<span class="notification-dot"></span>' : ''}
      </div>
      <p style="font-size:0.85rem; color:var(--text-dim); margin-top:2px;">${escapeHtml(n.message)}</p>
      <span class="mono" style="font-size:0.68rem; color:var(--line-dim);">${timeAgo(n.createdAt)}</span>
    </div>`;
}

async function loadDashboard() {
  try {
    const dash = await Api.get('/dashboard/owner');

    document.getElementById('stat-strip').innerHTML =
      statCard(dash.activeListings, 'Active listings') +
      statCard(dash.pendingRequests, 'Pending requests') +
      statCard(Math.round(dash.acceptanceRate) + '%', 'Acceptance rate') +
      statCard(dash.unreadMessages, 'Unread messages');

    document.getElementById('listings-table').innerHTML = dash.listings.length
      ? `<table class="data-table"><thead><tr><th>Title</th><th>Rent</th><th>Status</th><th>Views</th><th>Actions</th></tr></thead>
          <tbody>${dash.listings.map(listingRowHtml).join('')}</tbody></table>`
      : emptyState('∅', 'No listings yet', 'Post your first room to start receiving interest requests.');

    document.getElementById('notifications-list').innerHTML = dash.notifications.length
      ? dash.notifications.map(notificationRowHtml).join('')
      : '<p style="color:var(--text-dim);">No notifications yet.</p>';

    attachListingActions();
  } catch (err) {
    toastError(err.message);
  }
}

async function loadRequests() {
  try {
    const requests = await Api.get('/interests/received');
    document.getElementById('requests-list').innerHTML = requests.length
      ? requests.map(requestRowHtml).join('')
      : emptyState('→', 'No interest requests yet', 'Requests from tenants will appear here for you to review.');

    document.querySelectorAll('[data-accept]').forEach((btn) => btn.addEventListener('click', () => resolveInterest(btn.dataset.accept, 'accept')));
    document.querySelectorAll('[data-reject]').forEach((btn) => btn.addEventListener('click', () => resolveInterest(btn.dataset.reject, 'reject')));
  } catch (err) {
    toastError(err.message);
  }
}

async function resolveInterest(id, action) {
  try {
    await Api.post('/interests/' + id + '/' + action);
    toastSuccess(action === 'accept' ? 'Request accepted — chat is now open.' : 'Request declined.');
    loadRequests();
    loadDashboard();
  } catch (err) {
    toastError(err.message);
  }
}

function attachListingActions() {
  document.querySelectorAll('[data-fill]').forEach((btn) => btn.addEventListener('click', () => changeStatus(btn.dataset.fill, 'FILLED')));
  document.querySelectorAll('[data-archive]').forEach((btn) => btn.addEventListener('click', () => changeStatus(btn.dataset.archive, 'ARCHIVED')));
  document.querySelectorAll('[data-activate]').forEach((btn) => btn.addEventListener('click', () => changeStatus(btn.dataset.activate, 'ACTIVE')));
}

async function changeStatus(id, status) {
  if (status === 'FILLED') {
    const confirmed = await confirmDialog({ title: 'Mark as filled?', message: 'Tenants with pending or accepted interest will be notified. The listing leaves search results.', confirmLabel: 'Mark filled' });
    if (!confirmed) return;
  }
  try {
    await Api.patch('/listings/' + id + '/status?status=' + status);
    toastSuccess('Listing updated.');
    loadDashboard();
  } catch (err) {
    toastError(err.message);
  }
}

document.getElementById('mark-all-read').addEventListener('click', async () => {
  try {
    await Api.post('/notifications/read-all');
    loadDashboard();
  } catch (err) {
    toastError(err.message);
  }
});

loadDashboard();
loadRequests();
