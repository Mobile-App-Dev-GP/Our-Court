const express = require('express');
const fs = require('fs');
const path = require('path');

const app = express();
const PORT = process.env.PORT || 3001;

function getUnsplashAccessKey() {
    if (process.env.UNSPLASH_ACCESS_KEY) {
        return process.env.UNSPLASH_ACCESS_KEY;
    }
    try {
        const localPropsPath = path.join(__dirname, 'local.properties');
        if (fs.existsSync(localPropsPath)) {
            const content = fs.readFileSync(localPropsPath, 'utf8');
            const match = content.match(/UNSPLASH_ACCESS_KEY\s*=\s*(.+)/);
            if (match && match[1]) {
                return match[1].trim();
            }
        }
    } catch (_) {}
    return '';
}

app.get('/api/courts/photos', async (req, res) => {
    const accessKey = getUnsplashAccessKey();
    if (!accessKey) {
        return res.status(500).json({ error: 'UNSPLASH_ACCESS_KEY is not configured in local.properties or environment variable.' });
    }
    try {
        const fetch = (...args) => import('node-fetch').then(({default: fetch}) => fetch(...args));
        const response = await fetch('https://api.unsplash.com/search/photos?query=tennis+court&orientation=landscape&per_page=15', {
            headers: {
                'Authorization': `Client-ID ${accessKey}`
            }
        });
        const data = await response.json();
        if (!data.results) {
            return res.json({ photos: [] });
        }
        const photos = data.results.map(item => ({
            id: item.id,
            url: item.urls.regular || item.urls.small,
            photographerName: item.user.name,
            photographerUrl: item.user.links.html,
            unsplashUrl: item.links.html
        }));
        res.json({ photos });
    } catch (err) {
        res.status(500).json({ error: err.message });
    }
});

app.listen(PORT, () => {
    console.log(`Our Court Unsplash Server running on port ${PORT}`);
});
