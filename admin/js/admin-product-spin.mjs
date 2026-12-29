// Browser-side 360° turntable processor.
// Produces one compact JSON asset containing 36 WebP/JPEG frames per source video.
// Original videos remain on the user's device and are never uploaded.
const FRAME_COUNT = 36;
const once = (el, event) => new Promise((resolve, reject) => {
  el.addEventListener(event, resolve, { once: true });
  el.addEventListener('error', () => reject(new Error('Could not read one of the selected videos.')), { once: true });
});
async function loadVideo(file) {
  const video = document.createElement('video');
  video.muted = true; video.playsInline = true; video.preload = 'auto';
  video.src = URL.createObjectURL(file);
  await once(video, 'loadeddata');
  return video;
}
async function seek(video, index) {
  const done = once(video, 'seeked');
  video.currentTime = Math.max(.001, video.duration * index / FRAME_COUNT);
  await done;
}
async function scan(video) {
  const canvas = document.createElement('canvas');
  const width = canvas.width = 240, height = canvas.height = Math.round(240 * video.videoHeight / video.videoWidth);
  const ctx = canvas.getContext('2d', { willReadFrequently: true });
  const raw = []; let background;
  for (let i = 0; i < FRAME_COUNT; i++) {
    let x0 = width, y0 = height, x1 = 0, y1 = 0;
    await seek(video, i); ctx.drawImage(video, 0, 0, width, height);
    const pixels = ctx.getImageData(0, 0, width, height).data;
    const edges = [[], [], []];
    for (let y = 0; y < height; y++) for (let x = 0; x < width; x++) if (x < 4 || x >= width - 4 || y < 4) {
      const j = (y * width + x) * 4;
      for (let k = 0; k < 3; k++) edges[k].push(pixels[j + k]);
    }
    const bg = edges.map(a => { a.sort((p, q) => p - q); return a[a.length >> 1]; });
    background ||= bg;
    const cols = Array(width).fill(0), rows = Array(height).fill(0);
    for (let y = 0; y < height; y++) for (let x = 0; x < width; x++) {
      const j = (y * width + x) * 4;
      if (Math.abs(pixels[j] - bg[0]) + Math.abs(pixels[j + 1] - bg[1]) + Math.abs(pixels[j + 2] - bg[2]) > 50) { cols[x]++; rows[y]++; }
    }
    cols.forEach((n, x) => { if (n > 2) { x0 = Math.min(x0, x); x1 = Math.max(x1, x + 1); } });
    rows.forEach((n, y) => { if (n > 2) { y0 = Math.min(y0, y); y1 = Math.max(y1, y + 1); } });
    if (x1 <= x0 || y1 <= y0) { x0 = y0 = 0; x1 = width; y1 = height; }
    raw.push({ x: (x0 + x1) / 2, y: (y0 + y1) / 2, size: Math.max(x1 - x0, y1 - y0) });
  }
  const scale = video.videoWidth / width;
  const smooth = (i, key) => (raw[(i + FRAME_COUNT - 1) % FRAME_COUNT][key] + 2 * raw[i][key] + raw[(i + 1) % FRAME_COUNT][key]) / 4 * scale;
  return { centres: raw.map((_, i) => [smooth(i, 'x'), smooth(i, 'y')]), size: Math.max(...raw.map(x => x.size)) * scale, background: `rgb(${background})` };
}
async function frameSet(video, box, commonSize, row, total, report) {
  const canvas = document.createElement('canvas'); canvas.width = canvas.height = 800;
  const ctx = canvas.getContext('2d'), scale = 680 / commonSize, output = [];
  for (let i = 0; i < FRAME_COUNT; i++) {
    await seek(video, i);
    ctx.fillStyle = box.background; ctx.fillRect(0, 0, 800, 800);
    ctx.drawImage(video, 400 - box.centres[i][0] * scale, 400 - box.centres[i][1] * scale, video.videoWidth * scale, video.videoHeight * scale);
    const blob = await new Promise(resolve => canvas.toBlob(resolve, 'image/webp', .78));
    if (!blob) throw new Error('The browser could not encode a 360° frame.');
    output.push(await new Promise((resolve, reject) => {
      const reader = new FileReader(); reader.onload = () => resolve(reader.result); reader.onerror = reject; reader.readAsDataURL(blob);
    }));
    report?.(`Processing video ${row + 1}/${total}: frame ${i + 1}/${FRAME_COUNT}`);
  }
  return output;
}
export async function makeSpin(files, report = () => {}) {
  if (!files?.length || files.length > 3) throw new Error('Choose between 1 and 3 turntable videos.');
  const videos = [], boxes = [];
  try {
    for (const file of files) {
      if (!file.type.startsWith('video/')) throw new Error(`${file.name} is not a video.`);
      videos.push(await loadVideo(file));
      boxes.push(await scan(videos[videos.length - 1]));
    }
    const commonSize = Math.max(...boxes.map(x => x.size)), rows = [];
    for (let i = 0; i < videos.length; i++) rows.push(await frameSet(videos[i], boxes[i], commonSize, i, videos.length, report));
    return new Blob([JSON.stringify({ version: 1, frameCount: FRAME_COUNT, rows })], { type: 'application/json' });
  } finally {
    videos.forEach(video => URL.revokeObjectURL(video.src));
  }
}
