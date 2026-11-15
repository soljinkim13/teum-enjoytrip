// Time is the service's subject: update the available travel window from the real form.
const start = document.querySelector('#startTime');
const end = document.querySelector('#returnTime');
const output = document.querySelector('#timeWindow');
function updateWindow() {
  if (!start || !end || !output) return;
  const minutes = value => value.split(':').reduce((hours, part) => hours * 60 + Number(part), 0);
  const overnight = document.querySelector('[data-segment="trip-span"].active')?.dataset.value === 'overnight';
  const total = minutes(end.value) - minutes(start.value) + (overnight ? 1440 : 0);
  output.textContent = total > 0 ? `${Math.floor(total/60) || ''}${Math.floor(total/60) ? '시간' : ''}${total%60 ? ` ${total%60}분` : ''}의 틈` : '귀가 시간을 확인해 주세요';
}
start?.addEventListener('input', updateWindow);
end?.addEventListener('input', updateWindow);
document.querySelectorAll('[data-segment="trip-span"]').forEach(button => button.addEventListener('click', () => queueMicrotask(updateWindow)));
updateWindow();

const reduced = matchMedia('(prefers-reduced-motion: reduce)');
const photographs = [...document.querySelectorAll('.home-photos img')];
const places = ['서울, 한강','서울, 북촌','서울, 경복궁'];
let photo = 0;
setInterval(() => {
  if (document.hidden || reduced.matches || !photographs.length) return;
  photographs[photo].classList.remove('is-current');
  photo = (photo+1) % photographs.length;
  photographs[photo].classList.add('is-current');
  document.querySelector('#visualPlace').textContent = places[photo];
}, 7500);
const observer = new IntersectionObserver(entries => entries.forEach(entry => {
  if (entry.isIntersecting) { entry.target.classList.add('is-seen'); observer.unobserve(entry.target); }
}), {threshold:.08});
document.querySelectorAll('.sample-route,.home-examples h2,.home-section-copy,.home-discovery h2,.category-row,.home-discovery').forEach(element => {
  element.dataset.reveal = '';
  observer.observe(element);
});
