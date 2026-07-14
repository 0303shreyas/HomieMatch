/* ==========================================================================
   HomieMatch AI - Post / edit listing page
   ========================================================================== */

requireAuth(['OWNER']);
renderTopbar('post');

const editId = new URLSearchParams(window.location.search).get('id');
const form = document.getElementById('listing-form');
const photosInput = document.getElementById('photos');
const photoPreview = document.getElementById('photo-preview');
let existingImages = [];

const fields = ['title', 'description', 'monthlyRent', 'securityDeposit', 'city', 'area', 'fullAddress',
  'availableFrom', 'maxOccupancy', 'roomType', 'furnishingStatus', 'preferredTenantGender'];

async function loadForEdit() {
  if (!editId) return;
  document.getElementById('form-heading').textContent = 'Edit listing';
  document.getElementById('upload-hint').textContent = 'Add more photos below if you like.';
  try {
    const listing = await Api.get('/listings/' + editId);
    document.getElementById('title').value = listing.title;
    document.getElementById('description').value = listing.description;
    document.getElementById('monthlyRent').value = listing.monthlyRent;
    document.getElementById('securityDeposit').value = listing.securityDeposit || '';
    document.getElementById('city').value = listing.city;
    document.getElementById('area').value = listing.area;
    document.getElementById('fullAddress').value = listing.fullAddress;
    document.getElementById('availableFrom').value = listing.availableFrom;
    document.getElementById('maxOccupancy').value = listing.maxOccupancy;
    document.getElementById('roomType').value = listing.roomType;
    document.getElementById('furnishingStatus').value = listing.furnishingStatus;
    document.getElementById('preferredTenantGender').value = listing.preferredTenantGender;
    existingImages = listing.images || [];
    renderExistingImages();
  } catch (err) {
    toastError(err.message);
  }
}

function renderExistingImages() {
  photoPreview.innerHTML = existingImages.map((src) => `<img src="${escapeHtml(src)}" style="width:70px;height:70px;object-fit:cover;border:1.5px solid var(--line-dim);">`).join('');
}

photosInput.addEventListener('change', () => {
  const files = Array.from(photosInput.files || []);
  photoPreview.innerHTML = existingImages.map((src) => `<img src="${escapeHtml(src)}" style="width:70px;height:70px;object-fit:cover;border:1.5px solid var(--line-dim);">`).join('') +
    files.map((f) => `<span class="stamp">${escapeHtml(f.name)}</span>`).join('');
});

form.addEventListener('submit', async (e) => {
  e.preventDefault();
  const submitBtn = document.getElementById('submit-btn');
  setButtonLoading(submitBtn, true);
  try {
    const payload = {
      title: document.getElementById('title').value.trim(),
      description: document.getElementById('description').value.trim(),
      monthlyRent: Number(document.getElementById('monthlyRent').value),
      securityDeposit: document.getElementById('securityDeposit').value ? Number(document.getElementById('securityDeposit').value) : null,
      city: document.getElementById('city').value.trim(),
      area: document.getElementById('area').value.trim(),
      fullAddress: document.getElementById('fullAddress').value.trim(),
      availableFrom: document.getElementById('availableFrom').value,
      maxOccupancy: Number(document.getElementById('maxOccupancy').value),
      roomType: document.getElementById('roomType').value,
      furnishingStatus: document.getElementById('furnishingStatus').value,
      preferredTenantGender: document.getElementById('preferredTenantGender').value,
    };

    let listing;
    if (editId) {
      listing = await Api.put('/listings/' + editId, payload);
    } else {
      listing = await Api.post('/listings', payload);
    }

    const files = Array.from(photosInput.files || []);
    if (files.length) {
      const formData = new FormData();
      files.forEach((f) => formData.append('files', f));
      await Api.upload('/listings/' + listing.id + '/images', formData);
    }

    toastSuccess(editId ? 'Listing updated.' : 'Listing published.');
    window.location.href = '/owner-dashboard.html';
  } catch (err) {
    toastError(err.message);
  } finally {
    setButtonLoading(submitBtn, false);
  }
});

loadForEdit();
