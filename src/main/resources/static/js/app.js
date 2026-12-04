/**
 * InvoiceIQ – Shared JavaScript Utilities
 */

/**
 * Authenticated fetch wrapper.
 * Attaches JWT from localStorage if available.
 * Redirects to /login on 401.
 */
async function apiFetch(url, options = {}) {
    const token = localStorage.getItem('token');
    const headers = { 'Content-Type': 'application/json', ...(options.headers || {}) };
    if (token) headers['Authorization'] = 'Bearer ' + token;

    try {
        const res = await fetch(url, { ...options, headers });
        if (res.status === 401 || res.status === 403) {
            window.location.href = '/login';
            return null;
        }
        if (!res.ok) {
            const err = await res.json().catch(() => ({}));
            console.error('API error:', err);
            return null;
        }
        // Handle 204 No Content
        if (res.status === 204) return true;
        return await res.json();
    } catch (e) {
        console.error('Fetch error:', e);
        return null;
    }
}

/**
 * Formats a number as Indian currency string.
 */
function formatINR(amount) {
    return '₹' + Number(amount || 0).toLocaleString('en-IN', { minimumFractionDigits: 2 });
}

/**
 * Returns Bootstrap badge class for invoice status.
 */
function statusBadge(status) {
    const map = {
        VERIFIED: 'bg-success',
        DUPLICATE: 'bg-warning text-dark',
        ANOMALY: 'bg-danger',
        PENDING: 'bg-secondary'
    };
    return map[status] || 'bg-secondary';
}

/**
 * Shows a dismissible Bootstrap alert inside a container element.
 */
function showAlert(containerId, message, type = 'danger') {
    const el = document.getElementById(containerId);
    if (!el) return;
    el.innerHTML = `
        <div class="alert alert-${type} alert-dismissible fade show py-2 mb-3">
            ${message}
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>`;
}

// Apply dark mode on every page load
(function () {
    if (localStorage.getItem('darkMode') === 'true') {
        document.body.classList.add('dark-mode');
    }
})();
