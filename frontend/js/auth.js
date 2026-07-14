/* ==========================================================================
   HomieMatch AI - Login / Register page logic
   ========================================================================== */

redirectIfLoggedIn();

const registerForm = document.getElementById('register-form');
if (registerForm) {
  let selectedRole = new URLSearchParams(window.location.search).get('role') === 'OWNER' ? 'OWNER' : 'TENANT';

  const roleTenantBtn = document.getElementById('role-tenant');
  const roleOwnerBtn = document.getElementById('role-owner');

  function paintRole() {
    roleTenantBtn.classList.toggle('active', selectedRole === 'TENANT');
    roleOwnerBtn.classList.toggle('active', selectedRole === 'OWNER');
  }
  paintRole();

  roleTenantBtn.addEventListener('click', () => { selectedRole = 'TENANT'; paintRole(); });
  roleOwnerBtn.addEventListener('click', () => { selectedRole = 'OWNER'; paintRole(); });

  registerForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const submitBtn = document.getElementById('submit-btn');
    setButtonLoading(submitBtn, true);
    try {
      const payload = {
        fullName: document.getElementById('fullName').value.trim(),
        email: document.getElementById('email').value.trim(),
        phoneNumber: document.getElementById('phoneNumber').value.trim() || null,
        password: document.getElementById('password').value,
        role: selectedRole,
      };
      const auth = await Api.post('/auth/register', payload);
      Auth.set(auth);
      toastSuccess('Account created. Welcome to HomieMatch AI!');
      window.location.href = dashboardPathForRole(auth.role);
    } catch (err) {
      toastError(err.message);
    } finally {
      setButtonLoading(submitBtn, false);
    }
  });
}

const loginForm = document.getElementById('login-form');
if (loginForm) {
  loginForm.addEventListener('submit', async (e) => {
    e.preventDefault();
    const submitBtn = document.getElementById('submit-btn');
    setButtonLoading(submitBtn, true);
    try {
      const payload = {
        email: document.getElementById('email').value.trim(),
        password: document.getElementById('password').value,
      };
      const auth = await Api.post('/auth/login', payload);
      Auth.set(auth);
      toastSuccess('Welcome back, ' + auth.fullName.split(' ')[0] + '.');
      window.location.href = dashboardPathForRole(auth.role);
    } catch (err) {
      toastError(err.message);
    } finally {
      setButtonLoading(submitBtn, false);
    }
  });
}
