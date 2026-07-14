/* ==========================================================================
   HomieMatch AI - Listings browse/search page
   ========================================================================== */

renderTopbar('listings');

const grid = document.getElementById('results-grid');
const resultsCount = document.getElementById('results-count');
const paginationEl = document.getElementById('pagination');
const sortSelect = document.getElementById('sort-select');

let currentPage = 0;
const pageSize = 12;

function currentFilters() {
  return {
    keyword: document.getElementById('f-keyword').value.trim(),
    city: document.getElementById('f-city').value.trim(),
    minBudget: document.getElementById('f-min-budget').value,
    maxBudget: document.getElementById('f-max-budget').value,
    roomType: document.getElementById('f-room-type').value,
    furnishingStatus: document.getElementById('f-furnishing').value,
    gender: document.getElementById('f-gender').value,
    availableFrom: document.getElementById('f-available').value,
    sort: sortSelect.value,
  };
}

function buildQuery(filters, page) {
  const params = new URLSearchParams({ page, size: pageSize, sort: filters.sort });
  if (filters.keyword) params.set('keyword', filters.keyword);
  if (filters.city) params.set('city', filters.city);
  if (filters.minBudget) params.set('minBudget', filters.minBudget);
  if (filters.maxBudget) params.set('maxBudget', filters.maxBudget);
  if (filters.roomType) params.set('roomType', filters.roomType);
  if (filters.furnishingStatus) params.set('furnishingStatus', filters.furnishingStatus);
  if (filters.gender) params.set('gender', filters.gender);
  if (filters.availableFrom) params.set('availableFrom', filters.availableFrom);
  return params.toString();
}

function cardHtml(listing) {
  return listingCardHtml(listing);
}

async function loadResults() {
  grid.innerHTML = skeletonCards(6);
  resultsCount.textContent = 'Loading…';
  try {
    const filters = currentFilters();
    const query = buildQuery(filters, currentPage);
    const data = await Api.get('/search/listings?' + query);

    if (!data.content.length) {
      grid.innerHTML = emptyState('∅', 'No listings match yet', 'Try widening your budget range or clearing a filter.');
      resultsCount.textContent = '0 results';
      paginationEl.innerHTML = '';
      return;
    }

    grid.innerHTML = data.content.map(cardHtml).join('');
    resultsCount.textContent = data.totalElements + ' result' + (data.totalElements === 1 ? '' : 's');
    paginationControls(paginationEl, data.page, data.totalPages, (page) => {
      currentPage = page;
      loadResults();
      window.scrollTo({ top: 0, behavior: 'smooth' });
    });
  } catch (err) {
    grid.innerHTML = emptyState('!', 'Could not load listings', err.message);
    resultsCount.textContent = '';
  }
}

const debouncedReload = debounce(() => { currentPage = 0; loadResults(); }, 400);

['f-keyword', 'f-city', 'f-min-budget', 'f-max-budget'].forEach((id) => {
  document.getElementById(id).addEventListener('input', debouncedReload);
});
['f-room-type', 'f-furnishing', 'f-gender', 'f-available', 'sort-select'].forEach((id) => {
  document.getElementById(id).addEventListener('change', () => { currentPage = 0; loadResults(); });
});

document.getElementById('clear-filters').addEventListener('click', () => {
  ['f-keyword', 'f-city', 'f-min-budget', 'f-max-budget', 'f-available'].forEach((id) => document.getElementById(id).value = '');
  ['f-room-type', 'f-furnishing', 'f-gender'].forEach((id) => document.getElementById(id).value = '');
  sortSelect.value = 'NEWEST';
  currentPage = 0;
  loadResults();
});

loadResults();
