/* ==========================================================================
   HomieMatch AI - Tenant dashboard (module 9)
   ========================================================================== */

const tenantAuth = requireAuth(['TENANT']);
renderTopbar('dashboard');
document.getElementById('welcome-heading').textContent = 'Welcome back, ' + tenantAuth.fullName.split(' ')[0];

function statCard(value, label) {
  return `<div class="card stat-block"><span class="stat-value">${value}</span><span class="stat-label">${escapeHtml(label)}</span></div>`;
}

function interestRowHtml(interest) {
  return `
    <div class="card" style="margin-bottom:10px; display:flex; justify-content:space-between; align-items:center; flex-wrap:wrap; gap:10px;">
      <div>
        <strong>${escapeHtml(interest.listingTitle)}</strong>
        <div class="mono" style="font-size:0.78rem; color:var(--text-dim);">Compatibility ${interest.compatibilityScoreSnapshot ?? '—'}/100</div>
      </div>
      <div style="display:flex; align-items:center; gap:10px;">
        ${statusPillHtml(interest.status)}
        ${interest.status === 'PENDING' ? `<button class="btn btn-sm btn-ghost" data-withdraw="${interest.id}">Withdraw</button>` : ''}
        ${interest.status === 'ACCEPTED' ? `<a class="btn btn-sm btn-primary" href="/chat.html?interestId=${interest.id}">Message</a>` : ''}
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

async function load() {
  try {
    const dash = await Api.get('/dashboard/tenant');

    document.getElementById('stat-strip').innerHTML =
      statCard(dash.activeInterests.length, 'Active interests') +
      statCard(dash.savedListings.length, 'Saved listings') +
      statCard(Math.round(dash.averageCompatibility), 'Avg. match score') +
      statCard(dash.unreadMessages, 'Unread messages');

    document.getElementById('recommended-grid').innerHTML = dash.recommendedListings.length
      ? dash.recommendedListings.map(listingCardHtml).join('')
      : emptyState('∅', 'Complete your profile', 'Set your preferred location, budget and move-in date to see personalized matches.');

    document.getElementById('saved-grid').innerHTML = dash.savedListings.length
      ? dash.savedListings.map(listingCardHtml).join('')
      : emptyState('☆', 'Nothing saved yet', 'Save listings you like while browsing to find them here.');

    document.getElementById('recent-grid').innerHTML = dash.recentlyViewed.length
      ? dash.recentlyViewed.map(listingCardHtml).join('')
      : emptyState('◷', 'No recent activity', 'Listings you view will show up here.');

    document.getElementById('interests-list').innerHTML = dash.activeInterests.length
      ? dash.activeInterests.map(interestRowHtml).join('')
      : emptyState('→', 'No active requests', 'Send an interest request from any listing you like.');

    document.getElementById('notifications-list').innerHTML = dash.notifications.length
      ? dash.notifications.map(notificationRowHtml).join('')
      : '<p style="color:var(--text-dim);">No notifications yet.</p>';

    document.querySelectorAll('[data-withdraw]').forEach((btn) => {
      btn.addEventListener('click', async () => {
        const confirmed = await confirmDialog({ title: 'Withdraw request?', message: 'The owner will no longer see this interest request.', confirmLabel: 'Withdraw', danger: true });
        if (!confirmed) return;
        try {
          await Api.post('/interests/' + btn.dataset.withdraw + '/withdraw');
          toastSuccess('Request withdrawn.');
          load();
        } catch (err) {
          toastError(err.message);
        }
      });
    });
  } catch (err) {
    toastError(err.message);
  }
}

document.getElementById('mark-all-read').addEventListener('click', async () => {
  try {
    await Api.post('/notifications/read-all');
    load();
  } catch (err) {
    toastError(err.message);
  }
});

load();
