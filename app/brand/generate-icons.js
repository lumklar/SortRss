const sharp = require('sharp');
const toIco = require('to-ico');
const { Icns, IcnsImage } = require('@fiahfy/icns');
const fs = require('fs');
const path = require('path');

const src = path.join(__dirname, 'src/favicon.svg');
const outRoot = path.join(__dirname, 'build/icons');

const webDir = path.join(outRoot, 'web');
const androidResDir = path.join(outRoot, 'android/res');
const desktopDir = path.join(outRoot, 'desktop');
for (const dir of [webDir, androidResDir, desktopDir]) {
    fs.mkdirSync(dir, { recursive: true });
}

const png = (size) => sharp(src).resize(size, size).png().toBuffer();
const write = (file, buf) => {
    fs.writeFileSync(file, buf);
    console.log(`  ${path.relative(__dirname, file)} (${buf.length} bytes)`);
};

(async () => {
    const svg = fs.readFileSync(src);
    console.log('生成品牌图标：');

    // ---- Web: SVG 原样 + ICO（浏览器兜底）----
    fs.copyFileSync(src, path.join(webDir, 'favicon.svg'));
    console.log(`  app/brand/build/icons/web/favicon.svg`);
    write(path.join(webDir, 'favicon.ico'), await toIco(await Promise.all([16, 32, 48, 64].map(png))));

    // ---- Android: 传统 mipmap，5 档密度 ----
    const densities = [[48, 'mdpi'], [72, 'hdpi'], [96, 'xhdpi'], [144, 'xxhdpi'], [192, 'xxxhdpi']];
    for (const [size, density] of densities) {
        const dir = path.join(androidResDir, `mipmap-${density}`);
        fs.mkdirSync(dir, { recursive: true });
        write(path.join(dir, 'ic_launcher.png'), await png(size));
    }

    // ---- Desktop: Windows ICO / macOS ICNS / Linux PNG ----
    write(path.join(desktopDir, 'icon.ico'), await toIco(await Promise.all([32, 64, 128, 256].map(png))));

    const icns = new Icns();
    for (const [size, osType] of [[128, 'ic07'], [256, 'ic08'], [512, 'ic09'], [1024, 'ic10']]) {
        icns.append(IcnsImage.fromPNG(await png(size), osType));
    }
    write(path.join(desktopDir, 'icon.icns'), icns.data);
    write(path.join(desktopDir, 'icon.png'), await png(512));

    console.log('品牌图标生成完成。');
})().catch((err) => {
    console.error('品牌图标生成失败:', err);
    process.exit(1);
});
