/* ==========================================================================
   HomieMatch AI - Light / Dark theme toggle
   ========================================================================== */

const THEME_KEY = 'homiematch_theme';

function applyStoredTheme() {
  const saved = localStorage.getItem(THEME_KEY) || 'light';
  document.documentElement.setAttribute('data-theme', saved === 'dark' ? 'dark' : 'light');
}

function setTheme(theme) {
  localStorage.setItem(THEME_KEY, theme);
  document.documentElement.setAttribute('data-theme', theme);
  document.querySelectorAll('.theme-toggle button').forEach((btn) => {
    btn.classList.toggle('active', btn.dataset.theme === theme);
  });
}

const SUN_ICON = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="4"/><path d="M12 2v2M12 20v2M4.9 4.9l1.4 1.4M17.7 17.7l1.4 1.4M2 12h2M20 12h2M4.9 19.1l1.4-1.4M17.7 6.3l1.4-1.4"/></svg>';
const MOON_ICON = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M21 12.8A9 9 0 1 1 11.2 3a7 7 0 0 0 9.8 9.8z"/></svg>';

function renderThemeToggle(container) {
  if (!container) return;
  const current = localStorage.getItem(THEME_KEY) || 'light';
  container.innerHTML = `
    <div class="theme-toggle" role="group" aria-label="Light or dark mode">
      <button data-theme="light" class="${current === 'light' ? 'active' : ''}" aria-label="Light mode" title="Light mode">${SUN_ICON}</button>
      <button data-theme="dark" class="${current === 'dark' ? 'active' : ''}" aria-label="Dark mode" title="Dark mode">${MOON_ICON}</button>
    </div>`;
  container.querySelectorAll('button').forEach((btn) => {
    btn.addEventListener('click', () => setTheme(btn.dataset.theme));
  });
}

applyStoredTheme();
