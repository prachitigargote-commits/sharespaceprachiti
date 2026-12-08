import { execFileSync } from 'node:child_process';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const webDir = path.join(root, 'web');
const distDir = path.join(root, 'dist');
const distMediaDir = path.join(distDir, 'media');
const drawableDir = path.join(root, 'app', 'src', 'main', 'res', 'drawable');
const webMediaDir = path.join(webDir, 'media');

// 1. Verify Node / browser JS syntax
execFileSync(process.execPath, ['--check', path.join(root, 'server.mjs')], { stdio: 'inherit' });
execFileSync(process.execPath, ['--check', path.join(webDir, 'app.js')], { stdio: 'inherit' });

// 2. Populate dist/ with static web assets and studio media
fs.mkdirSync(distMediaDir, { recursive: true });
for (const file of ['index.html', 'styles.css', 'app.js', 'favicon.svg']) {
  const src = path.join(webDir, file);
  if (fs.existsSync(src)) {
    fs.copyFileSync(src, path.join(distDir, file));
  }
}

const favIco = path.join(root, 'public', 'favicon.ico');
if (fs.existsSync(favIco)) {
  fs.copyFileSync(favIco, path.join(distDir, 'favicon.ico'));
}

const mediaMap = {
  photo_dslr: 'listing_dslr_camera_1796700147286.jpg',
  photo_laptop: 'listing_laptop_pro_1796700149837.jpg',
  photo_drill: 'listing_cordless_drill_1796700149743.jpg',
  photo_headphones: 'listing_headphones_1796700150507.jpg',
  photo_guitar: 'listing_acoustic_guitar_1796700151215.jpg',
  photo_tent: 'listing_camping_tent_1796700152601.jpg',
  brand_logo: 'sharespace_brand_logo_1796707155461.jpg',
};

let copiedMedia = 0;
for (const [key, filename] of Object.entries(mediaMap)) {
  const src = fs.existsSync(path.join(drawableDir, filename))
    ? path.join(drawableDir, filename)
    : path.join(webMediaDir, filename);
  if (fs.existsSync(src)) {
    fs.copyFileSync(src, path.join(distMediaDir, `${key}.jpg`));
    copiedMedia += 1;
  }
}

console.log(`SHARESPACE web build complete (${copiedMedia} media assets copied to dist/media).`);
