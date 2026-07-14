/* ==========================================================================
   HomieMatch AI - Profile page
   ========================================================================== */

const auth = requireAuth(['TENANT', 'OWNER', 'ADMIN']);
renderTopbar('profile');

const tenantFields = document.getElementById('tenant-fields');
if (auth.role !== 'TENANT') tenantFields.style.display = 'none';

async function load() {
  try {
    const profile = await Api.get('/profile/me');
    document.getElementById('fullName').value = profile.fullName || '';
    document.getElementById('phoneNumber').value = profile.phoneNumber || '';
    document.getElementById('bio').value = profile.bio || '';

    if (auth.role === 'TENANT') {
      document.getElementById('occupation').value = profile.occupation || '';
      document.getElementById('preferredLocation').value = profile.preferredLocation || '';
      document.getElementById('budgetMin').value = profile.budgetMin ?? '';
      document.getElementById('budgetMax').value = profile.budgetMax ?? '';
      document.getElementById('preferredMoveInDate').value = profile.preferredMoveInDate || '';
    }

    if (profile.profilePhotoUrl) {
      document.getElementById('avatar-box').innerHTML = `<img src="${escapeHtml(profile.profilePhotoUrl)}" alt="Profile photo">`;
    }

    document.getElementById('completion-fill').style.width = profile.profileCompletionPercent + '%';
    document.getElementById('completion-text').textContent = profile.profileCompletionPercent + '% complete';
  } catch (err) {
    toastError(err.message);
  }
}

document.getElementById('profile-form').addEventListener('submit', async (e) => {
  e.preventDefault();
  const submitBtn = document.getElementById('submit-btn');
  setButtonLoading(submitBtn, true);
  try {
    if (auth.role === 'TENANT') {
      await Api.put('/profile/tenant', {
        fullName: document.getElementById('fullName').value.trim(),
        phoneNumber: document.getElementById('phoneNumber').value.trim(),
        bio: document.getElementById('bio').value.trim(),
        occupation: document.getElementById('occupation').value.trim(),
        preferredLocation: document.getElementById('preferredLocation').value.trim(),
        budgetMin: document.getElementById('budgetMin').value ? Number(document.getElementById('budgetMin').value) : null,
        budgetMax: document.getElementById('budgetMax').value ? Number(document.getElementById('budgetMax').value) : null,
        preferredMoveInDate: document.getElementById('preferredMoveInDate').value || null,
      });
    } else {
      await Api.put('/profile/owner', {
        fullName: document.getElementById('fullName').value.trim(),
        phoneNumber: document.getElementById('phoneNumber').value.trim(),
        bio: document.getElementById('bio').value.trim(),
      });
    }
    toastSuccess('Profile saved.');
    load();
  } catch (err) {
    toastError(err.message);
  } finally {
    setButtonLoading(submitBtn, false);
  }
});

document.getElementById('upload-photo-btn').addEventListener('click', () => {
  document.getElementById('photo-input').click();
});

document.getElementById('photo-input').addEventListener('change', async (e) => {
  const file = e.target.files[0];
  if (!file) return;
  try {
    const formData = new FormData();
    formData.append('file', file);
    const profile = await Api.upload('/profile/photo', formData);
    document.getElementById('avatar-box').innerHTML = `<img src="${escapeHtml(profile.profilePhotoUrl)}" alt="Profile photo">`;
    toastSuccess('Photo updated.');
  } catch (err) {
    toastError(err.message);
  }
});

load();
