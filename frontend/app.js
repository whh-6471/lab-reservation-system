/**
 * 前端骨架：调用后端 /api/health，验证前后端是否连通
 * 不包含任何业务逻辑
 */
const API_BASE = 'http://localhost:8080';
const HEALTH_URL = `${API_BASE}/api/health`;

const statusEl = document.getElementById('status');
const detailEl = document.getElementById('detail');
const retryBtn = document.getElementById('retry');

function setStatus(text, state) {
    statusEl.textContent = text;
    statusEl.className = `status ${state}`;
}

async function checkHealth() {
    setStatus('正在检测…', 'checking');
    detailEl.textContent = '';
    const startedAt = Date.now();

    try {
        const res = await fetch(HEALTH_URL, { headers: { Accept: 'application/json' } });
        if (!res.ok) {
            throw new Error(`HTTP ${res.status}`);
        }
        const body = await res.json();
        if (body.code !== 0) {
            throw new Error(body.message || '返回码异常');
        }
        setStatus('后端已连接', 'ok');
        detailEl.textContent = [
            `接口：${HEALTH_URL}`,
            `耗时：${Date.now() - startedAt} ms`,
            `响应：${JSON.stringify(body)}`
        ].join('\n');
    } catch (err) {
        setStatus('后端未连接', 'fail');
        detailEl.textContent = [
            `接口：${HEALTH_URL}`,
            `原因：${err.message}`,
            '请确认后端已在 8080 端口启动（mvn spring-boot:run）。'
        ].join('\n');
    }
}

retryBtn.addEventListener('click', checkHealth);
checkHealth();
