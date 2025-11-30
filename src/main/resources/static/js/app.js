function openTab(tabId) {
    document.querySelectorAll('.tab-content').forEach(t => t.classList.remove('active'));
    document.querySelectorAll('.tab-btn').forEach(b => b.classList.remove('active'));
    document.getElementById(tabId).classList.add('active');
    event.currentTarget.classList.add('active');
}

async function ingestFile() {
    const fileInput = document.getElementById('ingestFile');
    const resultDiv = document.getElementById('ingestResult');
    const checkboxes = document.querySelectorAll('input[name="ingestModels"]:checked');
    
    if (!fileInput.files[0]) {
        alert("Please select a file.");
        return;
    }
    if (checkboxes.length === 0) {
        alert("Please select at least one model.");
        return;
    }

    const models = Array.from(checkboxes).map(cb => cb.value);
    const strategy = document.getElementById('ingestStrategy').value;
    
    const formData = new FormData();
    formData.append('file', fileInput.files[0]);
    // Add each model as a separate form key so Spring can bind to List<String>
    models.forEach(m => formData.append('models', m));
    formData.append('strategy', strategy);
    // optional token-target params
    const tokenTarget = document.getElementById('ingestTokenTarget').value;
    const charsPerToken = document.getElementById('ingestCharsPerToken').value;
    if (tokenTarget && parseInt(tokenTarget) > 0) {
        formData.append('tokenTarget', tokenTarget);
        formData.append('charsPerToken', charsPerToken || '4.0');
    }

    resultDiv.innerText = "Processing... This may take a while.";

    try {
        const response = await fetch('/ingest-file', {
            method: 'POST',
            body: formData
        });
        const text = await response.text();
        resultDiv.innerText = text;
    } catch (error) {
        resultDiv.innerText = "Error: " + error;
    }
}

async function batchIngest() {
    const path = document.getElementById('batchPath').value || 'dataset/spring/';
    const modelsRaw = document.getElementById('batchModels').value || '';
    const models = modelsRaw.split(',').map(m => m.trim()).filter(Boolean);
    const strategy = document.getElementById('batchStrategy').value || 'FIXED_SIZE';
    const tokenTarget = parseInt(document.getElementById('batchTokenTarget').value || 0);
    const charsPerToken = parseFloat(document.getElementById('batchCharsPerToken').value || 4.0);

    const resultDiv = document.getElementById('batchResult');
    if (models.length === 0) {
        alert('Please specify one or more models (comma-separated).');
        return;
    }

    resultDiv.innerText = 'Starting batch ingestion...';

    const payload = { models, path, strategy };
    if (tokenTarget > 0) {
        payload.tokenTarget = tokenTarget;
        payload.charsPerToken = charsPerToken;
    }

    try {
        const response = await fetch('/batch-ingest', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        const text = await response.text();
        resultDiv.innerText = text;
    } catch (err) {
        resultDiv.innerText = 'Error: ' + err;
    }
}

async function search() {
    const query = document.getElementById('searchQuery').value;
    const model = document.getElementById('searchModel').value;
    const topK = document.getElementById('searchTopK').value;
    const resultsDiv = document.getElementById('searchResults');

    if (!query) return;

    resultsDiv.innerHTML = "Searching...";

    try {
        const response = await fetch('/search', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ model, query, topK: parseInt(topK) })
        });
        const results = await response.json();

        resultsDiv.innerHTML = "";
        if (results.length === 0) {
            resultsDiv.innerHTML = "<p>No results found.</p>";
            return;
        }

        results.forEach(res => {
            const div = document.createElement('div');
            div.className = 'result-item';
            div.innerHTML = `
                <div class="result-meta">
                    <span>Source: ${res.source}</span>
                    <span class="result-score">Score: ${res.similarity.toFixed(4)}</span>
                </div>
                <div>${res.content}</div>
            `;
            resultsDiv.appendChild(div);
        });
    } catch (error) {
        resultsDiv.innerText = "Error: " + error;
    }
}

async function compareModels() {
    const query = document.getElementById('compareQuery').value;
    const checkboxes = document.querySelectorAll('input[name="compareModels"]:checked');
    const resultsDiv = document.getElementById('compareResults');

    if (!query) return;
    if (checkboxes.length === 0) {
        alert("Select models to compare.");
        return;
    }

    const models = Array.from(checkboxes).map(cb => cb.value);
    resultsDiv.innerHTML = "Comparing... (This might be slow)";

    try {
        const response = await fetch('/compare', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ query, models, topK: 5 })
        });
        const data = await response.json();

        resultsDiv.innerHTML = "";
        
        models.forEach(model => {
            const modelData = data[model];
            if (!modelData) return;

            const col = document.createElement('div');
            col.className = 'model-column';
            col.innerHTML = `<h3>${model} <br><small>${modelData.latency_ms}ms</small></h3>`;

            modelData.results.forEach(res => {
                const item = document.createElement('div');
                item.className = 'result-item';
                item.innerHTML = `
                    <div class="result-meta">
                        <span>#${res.rank}</span>
                        <span class="result-score">${res.similarity.toFixed(4)}</span>
                    </div>
                    <div style="font-size: 0.9em">${res.content.substring(0, 150)}...</div>
                `;
                col.appendChild(item);
            });
            resultsDiv.appendChild(col);
        });

    } catch (error) {
        resultsDiv.innerText = "Error: " + error;
    }
}

async function generateEmbedding() {
    const text = document.getElementById('debugText').value;
    const model = document.getElementById('debugModel').value;
    const resultDiv = document.getElementById('debugResult');

    if (!text) return;
    resultDiv.innerText = "Generating...";

    try {
        const response = await fetch('/embed', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ model, text })
        });
        const data = await response.json();
        resultDiv.innerText = JSON.stringify(data.embedding.slice(0, 10), null, 2) + "\n... (truncated)";
    } catch (error) {
        resultDiv.innerText = "Error: " + error;
    }
}

async function chunkStats() {
    const text = document.getElementById('debugText').value;
    const strategy = document.getElementById('debugChunkStrategy').value;
    const charsPerToken = parseFloat(document.getElementById('debugCharsPerToken').value || 4.0);
    const resultDiv = document.getElementById('chunkStatsResult');

    if (!text) {
        alert('Enter text to analyze chunk/token stats.');
        return;
    }

    resultDiv.innerText = 'Estimating...';

    try {
        const response = await fetch('/debug/chunk-stats', {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ text, strategy, charsPerToken })
        });
        const data = await response.json();
        resultDiv.innerHTML = `<pre>${JSON.stringify(data, null, 2)}</pre>`;
    } catch (err) {
        resultDiv.innerText = 'Error: ' + err;
    }
}
