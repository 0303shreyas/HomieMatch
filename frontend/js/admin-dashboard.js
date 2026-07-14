/* ==========================================================================
   HomieMatch AI - Admin dashboard (modules 9 & 10)
   ========================================================================== */

requireAuth(['ADMIN']);
renderTopbar('dashboard');

function statCard(value, label) {
  return `<div class="card stat-block"><span class="stat-value">${value}</span><span class="stat-label">${escapeHtml(label)}</span></div>`;
}

async function loadStats() {
  try {
    const dash = await Api.get('/dashboard/admin');
    document.getElementById('stat-strip').innerHTML =
      statCard(dash.totalUsers, 'Total users') +
      statCard(dash.totalTenants, 'Tenants') +
      statCard(dash.totalOwners, 'Owners') +
      statCard(dash.totalListings, 'Total listings');
    document.getElementById('stat-strip-2').innerHTML =
      statCard(dash.activeListings, 'Active listings') +
      statCard(dash.pendingInterests, 'Pending interests') +
      statCard(dash.aiRequestsProcessed, 'AI requests processed') +
      statCard(dash.emailsSent + '/' + (dash.emailsSent + dash.emailsFailed), 'Emails sent / total');

    document.getElementById('tab-activity').innerHTML = dash.recentActivity.length
      ? `<table class="data-table"><thead><tr><th>Event</th><th>Description</th><th>When</th></tr></thead>
          <tbody>${dash.recentActivity.map(a => `<tr><td class="mono">${escapeHtml(a.eventType)}</td><td>${escapeHtml(a.description)}</td><td class="mono">${timeAgo(a.createdAt)}</td></tr>`).join('')}</tbody></table>`
      : emptyState('∅', 'No activity yet', 'Platform events will appear here as they happen.');
  } catch (err) {
    toastError(err.message);
  }
}

function userRowHtml(u) {
  return `
    <tr>
      <td>${escapeHtml(u.fullName)}</td>
      <td>${escapeHtml(u.email)}</td>
      <td class="mono">${u.role}</td>
      <td>${statusPillHtml(u.enabled ? 'ENABLED' : 'DISABLED')}</td>
      <td style="display:flex; gap:6px;">
        ${u.role !== 'ADMIN' ? `
          ${u.enabled
            ? `<button class="btn btn-sm btn-danger" data-disable="${u.id}">Disable</button>`
            : `<button class="btn btn-sm btn-good" data-enable="${u.id}">Enable</button>`}
          <button class="btn btn-sm btn-ghost" data-delete-user="${u.id}">Delete</button>` : '<span class="mono" style="color:var(--text-dim);">—</span>'}
      </td>
    </tr>`;
}

async function loadUsers(search = '') {
  try {
    const data = await Api.get('/admin/users?search=' + encodeURIComponent(search) + '&size=50');
    document.getElementById('users-table').innerHTML = data.content.length
      ? `<table class="data-table"><thead><tr><th>Name</th><th>Email</th><th>Role</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>${data.content.map(userRowHtml).join('')}</tbody></table>`
      : emptyState('∅', 'No users found', 'Try a different search term.');

    document.querySelectorAll('[data-disable]').forEach(b => b.addEventListener('click', () => userAction(b.dataset.disable, 'disable')));
    document.querySelectorAll('[data-enable]').forEach(b => b.addEventListener('click', () => userAction(b.dataset.enable, 'enable')));
    document.querySelectorAll('[data-delete-user]').forEach(b => b.addEventListener('click', () => deleteUser(b.dataset.deleteUser)));
  } catch (err) {
    toastError(err.message);
  }
}

async function userAction(id, action) {
  try {
    await Api.post('/admin/users/' + id + '/' + action);
    toastSuccess('User ' + (action === 'disable' ? 'disabled' : 'enabled') + '.');
    loadUsers(document.getElementById('user-search').value.trim());
  } catch (err) {
    toastError(err.message);
  }
}

async function deleteUser(id) {
  const confirmed = await confirmDialog({ title: 'Delete this user?', message: 'This soft-deletes the account. This action cannot easily be undone.', confirmLabel: 'Delete', danger: true });
  if (!confirmed) return;
  try {
    await Api.del('/admin/users/' + id);
    toastSuccess('User deleted.');
    loadUsers(document.getElementById('user-search').value.trim());
  } catch (err) {
    toastError(err.message);
  }
}

function listingRowHtml(l) {
  return `
    <tr>
      <td>${escapeHtml(l.title)}</td>
      <td>${escapeHtml(l.ownerName)}</td>
      <td>${escapeHtml(l.city)}</td>
      <td>${formatCurrency(l.monthlyRent)}</td>
      <td>${statusPillHtml(l.deleted ? 'REMOVED' : l.status)}</td>
      <td>
        ${l.deleted
          ? `<button class="btn btn-sm btn-good" data-restore="${l.id}">Restore</button>`
          : `<button class="btn btn-sm btn-danger" data-remove="${l.id}">Remove</button>`}
      </td>
    </tr>`;
}

async function loadListings(search = '') {
  try {
    const data = await Api.get('/admin/listings?search=' + encodeURIComponent(search) + '&size=50');
    document.getElementById('listings-table').innerHTML = data.content.length
      ? `<table class="data-table"><thead><tr><th>Title</th><th>Owner</th><th>City</th><th>Rent</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>${data.content.map(listingRowHtml).join('')}</tbody></table>`
      : emptyState('∅', 'No listings found', 'Try a different search term.');

    document.querySelectorAll('[data-remove]').forEach(b => b.addEventListener('click', () => listingAction(b.dataset.remove, 'remove')));
    document.querySelectorAll('[data-restore]').forEach(b => b.addEventListener('click', () => listingAction(b.dataset.restore, 'restore')));
  } catch (err) {
    toastError(err.message);
  }
}

async function listingAction(id, action) {
  try {
    if (action === 'remove') {
      await Api.del('/admin/listings/' + id);
    } else {
      await Api.post('/admin/listings/' + id + '/restore');
    }
    toastSuccess('Listing ' + (action === 'remove' ? 'removed' : 'restored') + '.');
    loadListings(document.getElementById('listing-search').value.trim());
  } catch (err) {
    toastError(err.message);
  }
}

document.querySelectorAll('.admin-tabs button').forEach((btn) => {
  btn.addEventListener('click', () => {
    document.querySelectorAll('.admin-tabs button').forEach(b => b.classList.remove('active'));
    btn.classList.add('active');
    document.querySelectorAll('.admin-tab-panel').forEach(p => p.style.display = 'none');
    document.getElementById('tab-' + btn.dataset.tab).style.display = 'block';
  });
});

document.getElementById('user-search').addEventListener('input', debounce(() => loadUsers(document.getElementById('user-search').value.trim()), 350));
document.getElementById('listing-search').addEventListener('input', debounce(() => loadListings(document.getElementById('listing-search').value.trim()), 350));

loadStats();
loadUsers();
loadListings();
