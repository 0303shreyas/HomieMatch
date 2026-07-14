/* ==========================================================================
   HomieMatch AI - Route guard + shared top navigation renderer
   ========================================================================== */

function requireAuth(allowedRoles) {
  const auth = Auth.get();
  if (!auth?.accessToken) {
    window.location.href = '/login.html';
    return null;
  }
  if (allowedRoles && !allowedRoles.includes(auth.role)) {
    window.location.href = '/index.html';
    return null;
  }
  return auth;
}

function redirectIfLoggedIn() {
  const auth = Auth.get();
  if (auth?.accessToken) {
    window.location.href = dashboardPathForRole(auth.role);
  }
}

function dashboardPathForRole(role) {
  if (role === 'TENANT') return '/tenant-dashboard.html';
  if (role === 'OWNER') return '/owner-dashboard.html';
  if (role === 'ADMIN') return '/admin-dashboard.html';
  return '/index.html';
}

function logout() {
  const auth = Auth.get();
  if (auth?.refreshToken) {
    Api.post('/auth/logout', { refreshToken: auth.refreshToken }).catch(() => {});
  }
  Auth.clear();
  window.location.href = '/login.html';
}

function renderTopbar(activeKey) {
  const mount = document.getElementById('topbar-mount');
  if (!mount) return;
  const auth = Auth.get();
  const loggedIn = !!auth?.accessToken;
  const role = auth?.role;

  let navLinks = '';
  let authActions = '';
  if (!loggedIn) {
    navLinks = `<a href="/listings.html" data-key="listings">Browse</a>`;
    authActions = `
      <a href="/login.html" data-key="login" class="btn btn-sm btn-ghost">Sign in</a>
      <a href="/register.html" data-key="register" class="btn btn-sm btn-primary">Register</a>`;
  } else if (role === 'TENANT') {
    navLinks = `
      <a href="/tenant-dashboard.html" data-key="dashboard">Dashboard</a>
      <a href="/listings.html" data-key="listings">Browse</a>
      <a href="/chat.html" data-key="chat">Messages</a>
      <a href="/profile.html" data-key="profile">Profile</a>`;
  } else if (role === 'OWNER') {
    navLinks = `
      <a href="/owner-dashboard.html" data-key="dashboard">Dashboard</a>
      <a href="/post-listing.html" data-key="post">Post a room</a>
      <a href="/chat.html" data-key="chat">Messages</a>
      <a href="/profile.html" data-key="profile">Profile</a>`;
  } else if (role === 'ADMIN') {
    navLinks = `<a href="/admin-dashboard.html" data-key="dashboard">Admin</a>`;
  }

  mount.innerHTML = `
    <header class="topbar">
      <a class="brand" href="${loggedIn ? dashboardPathForRole(role) : '/index.html'}" style="display:flex;align-items:center;gap:10px;">
        <span class="brand-mark"><span>H</span></span>
        <span class="brand-name">HomieMatch AI<small>Rent &amp; Flatmate Finder</small></span>
      </a>
      <nav>${navLinks}</nav>
      <div style="display:flex;align-items:center;gap:10px;">
        <div id="theme-toggle-mount"></div>
        ${authActions}
        ${loggedIn ? `<button class="btn btn-sm btn-ghost" id="logout-btn">Log out</button>` : ''}
      </div>
    </header>`;

  renderThemeToggle(document.getElementById('theme-toggle-mount'));

  const activeLink = mount.querySelector(`a[data-key="${activeKey}"]`);
  if (activeLink) activeLink.classList.add('active');

  const logoutBtn = document.getElementById('logout-btn');
  if (logoutBtn) logoutBtn.addEventListener('click', logout);
}
