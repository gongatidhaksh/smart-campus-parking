const lots = [
  { id: 'north', name: 'North Campus Lot', location: 'Library & Engineering Block', type: 'CAR', total: 18, available: 8, tag: 'POPULAR' },
  { id: 'east', name: 'East Gate Parking', location: 'Main entrance · East Gate', type: 'CAR', total: 14, available: 6, tag: 'EASY ACCESS' },
  { id: 'faculty', name: 'Faculty & Staff Lot', location: 'Admin Building · Zone C', type: 'CAR', total: 10, available: 3, tag: 'FILLING UP' },
  { id: 'bike', name: 'Cycle & Two-Wheeler Bay', location: 'Student Centre · South side', type: 'MOTORCYCLE', total: 10, available: 5, tag: 'OPEN' },
  { id: 'green', name: 'Green Mobility Hub', location: 'Sports Complex · West side', type: 'BICYCLE', total: 6, available: 2, tag: 'OPEN' }
];
const typeLabels = { CAR: 'Car parking', MOTORCYCLE: 'Motorcycle parking', BICYCLE: 'Bicycle parking' };
let activeFilter = 'ALL';
let reservations = JSON.parse(localStorage.getItem('parkwise-reservations') || '[]');
const $ = (s) => document.querySelector(s);

function renderLots() {
  const filtered = lots.filter(lot => activeFilter === 'ALL' || lot.type === activeFilter);
  $('#lot-grid').innerHTML = filtered.map(lot => {
    const occupied = lot.total - lot.available;
    const busy = lot.available <= 3;
    return `<article class="lot-card"><div class="lot-head"><div><div class="lot-name">${lot.name}</div><div class="lot-location">⌖ &nbsp;${lot.location}</div></div><span class="lot-tag ${busy ? 'busy' : ''}">${lot.tag}</span></div><div class="lot-visual"><div class="parking-lines"><i></i><i></i><i></i><i></i><i></i><i></i></div><div class="spot-row">${Array.from({length: 6}, (_, i) => `<span class="spot ${i < Math.min(lot.available, 4) ? 'free' : ''}">${i < Math.min(lot.available, 4) ? '✓' : '·'}</span>`).join('')}</div></div><div class="lot-detail"><div><div class="availability">${lot.available}<small> / ${lot.total} spots</small></div><div class="lot-type">${typeLabels[lot.type]}</div></div><div class="progress" style="width:70px;margin:0"><i style="width:${Math.round(occupied/lot.total*100)}%;background:${busy ? '#d8a66d' : '#8cae7b'}"></i></div></div><div class="lot-bottom"><div class="lot-price"><b>₹20</b> / hour</div><button class="book-link" data-book="${lot.id}" ${lot.available === 0 ? 'disabled' : ''}>${lot.available ? 'Reserve a spot →' : 'Full'}</button></div></article>`;
  }).join('');
  document.querySelectorAll('[data-book]').forEach(btn => btn.addEventListener('click', () => openBooking(btn.dataset.book)));
  const totalSpaces = lots.reduce((sum, lot) => sum + lot.total, 0);
  const openSpaces = lots.reduce((sum, lot) => sum + lot.available, 0);
  $('#available-count').innerHTML = `${openSpaces}<span> / ${totalSpaces}</span>`;
  $('#all-total').textContent = totalSpaces;
  const percent = Math.round((totalSpaces - openSpaces) / totalSpaces * 100);
  $('#occupancy-pct').textContent = `${percent}%`;
  $('#occupancy-bar').style.width = `${percent}%`;
  $('#booking-count').textContent = 12 + reservations.length;
}

function renderBookings() {
  const list = $('#bookings-list');
  if (!reservations.length) {
    list.innerHTML = '<div class="empty-bookings">No bookings yet. Reserve a spot to see it here.</div>';
    return;
  }
  list.innerHTML = reservations.map((b, i) => `<div class="booking-row"><div class="booking-icon">⌗</div><div class="booking-info"><b>${b.lotName}</b><small>${b.plate} · ${b.arrival} · ${typeLabels[b.type]}</small></div><span class="booking-status">CONFIRMED</span><button class="cancel-booking" data-cancel="${i}" aria-label="Cancel booking">×</button></div>`).join('');
  document.querySelectorAll('[data-cancel]').forEach(btn => btn.addEventListener('click', () => cancelBooking(Number(btn.dataset.cancel))));
}

function openBooking(lotId) {
  const lot = lots.find(item => item.id === lotId);
  const select = $('#lot-select');
  select.innerHTML = lots.filter(item => item.available > 0).map(item => `<option value="${item.id}" ${item.id === lotId ? 'selected' : ''}>${item.name} — ${item.available} available</option>`).join('');
  $('#vehicle-type').value = lot.type;
  $('#arrival').value = new Date(Date.now() + 30 * 60000).toTimeString().slice(0, 5);
  $('#plate').value = '';
  $('#form-message').textContent = '';
  $('#booking-dialog').showModal();
}

function cancelBooking(index) {
  const [booking] = reservations.splice(index, 1);
  const lot = lots.find(item => item.id === booking.lotId);
  if (lot) lot.available++;
  save();
  renderLots(); renderBookings();
  showToast('Your booking was cancelled.');
}

function save() {
  localStorage.setItem('parkwise-reservations', JSON.stringify(reservations));
  localStorage.setItem('parkwise-lot-availability', JSON.stringify(lots.map(({ id, available }) => ({ id, available }))));
}

function showToast(message) {
  const toast = $('#toast');
  toast.textContent = message;
  toast.classList.add('show');
  setTimeout(() => toast.classList.remove('show'), 2600);
}

const savedAvailability = JSON.parse(localStorage.getItem('parkwise-lot-availability') || '[]');
savedAvailability.forEach(saved => { const lot = lots.find(item => item.id === saved.id); if (lot) lot.available = saved.available; });
$('#today').textContent = new Intl.DateTimeFormat('en-IN', { weekday: 'short', day: 'numeric', month: 'short', year: 'numeric' }).format(new Date());
document.querySelectorAll('.filter').forEach(button => button.addEventListener('click', () => {
  document.querySelectorAll('.filter').forEach(item => item.classList.remove('active'));
  button.classList.add('active'); activeFilter = button.dataset.filter; renderLots();
}));
$('#jump-book').addEventListener('click', () => { document.querySelector('#parking-map').scrollIntoView({ behavior: 'smooth' }); setTimeout(() => openBooking('north'), 350); });
$('#booking-form').addEventListener('submit', event => {
  event.preventDefault();
  const lot = lots.find(item => item.id === $('#lot-select').value);
  const type = $('#vehicle-type').value;
  if (!lot || lot.available < 1) { $('#form-message').textContent = 'That lot just filled up. Please choose another.'; return; }
  if (lot.type !== type) { $('#form-message').textContent = `Choose a ${typeLabels[lot.type].toLowerCase()} lot for this vehicle.`; return; }
  const plate = $('#plate').value.trim().toUpperCase();
  if (!plate) { $('#form-message').textContent = 'Enter your vehicle plate to continue.'; return; }
  lot.available--;
  reservations.unshift({ lotId: lot.id, lotName: lot.name, type, plate, arrival: $('#arrival').value });
  save(); renderLots(); renderBookings(); $('#booking-dialog').close();
  showToast(`Spot reserved at ${lot.name}. See you soon!`);
});
renderLots(); renderBookings();
