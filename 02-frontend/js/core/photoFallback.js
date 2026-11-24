// Real local example photography. Never label a substitute as a venue's own photo.
export const EXAMPLE_PHOTO = 'assets/images/photos/seoul-river.webp';
export function markExamplePhoto(img) {
  img.dataset.examplePhoto = 'true';
  img.alt = '여행 예시 사진 — 해당 장소의 실제 사진이 아닙니다';
  img.title = img.alt;
  const parent = img.parentElement;
  if (!parent || parent.querySelector('.photo-example-label')) return;
  if (getComputedStyle(parent).position === 'static') parent.style.position = 'relative';
  const label = document.createElement('span');
  label.className = 'photo-example-label';
  label.textContent = '예시 사진';
  parent.append(label);
}
function inspect(img) {
  if (!(img instanceof HTMLImageElement)) return;
  if (img.dataset.examplePhoto === 'true') markExamplePhoto(img);
  if (img.complete && img.naturalWidth === 0 && img.getAttribute('src')) recover(img);
}
function recover(img) {
  if (!(img instanceof HTMLImageElement) || img.dataset.photoRecovered) return;
  img.dataset.photoRecovered = 'true';
  img.src = EXAMPLE_PHOTO;
  markExamplePhoto(img);
}
document.addEventListener('error', event => recover(event.target), true);
new MutationObserver(records => {
  for (const record of records) for (const node of record.addedNodes) {
    if (!(node instanceof Element)) continue;
    if (node.matches('img')) inspect(node);
    node.querySelectorAll('img').forEach(inspect);
  }
}).observe(document.documentElement, {childList:true,subtree:true});
document.querySelectorAll('img').forEach(inspect);
