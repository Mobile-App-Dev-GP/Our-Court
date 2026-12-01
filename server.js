const express = require('express');
const app = express();
const PORT = process.env.PORT || 3000;

app.get('/api/courts/photos', async (req, res) => {
    const accessKey = process.env.UNSPLASH_ACCESS_KEY;
    if (!accessKey) {
        return res.status(500).json({ error: 'UNSPLASH_ACCESS_KEY environment variable is not configured on the server.' });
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
