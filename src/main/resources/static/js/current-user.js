/*
 * Current user + CSRF for the page's JavaScript.
 * Replaces the old user-toggle.js: the logged-in user now comes from the
 * server session (Spring Security), not from a dropdown + localStorage.
 *
 * - Amazin.getCurrentUserId() returns the logged-in user's id, or null for guests.
 * - Every POST/PATCH/PUT/DELETE fetch() automatically gets Spring's CSRF token header,
 *   so cart.js and checkout.js work without changes.
 */
(function () {
    function meta(name) {
        const tag = document.querySelector('meta[name="' + name + '"]');
        return tag && tag.content ? tag.content : null;
    }

    const userId = meta('amazin-user-id');
    const csrfToken = meta('_csrf');
    const csrfHeader = meta('_csrf_header');

    // Clean up the id saved by the old user toggle
    try { localStorage.removeItem('amazin.currentUserId'); } catch (e) { /* storage blocked */ }

    // Add the CSRF header to requests that change data
    const SAFE_METHODS = ['GET', 'HEAD', 'OPTIONS', 'TRACE'];
    const originalFetch = window.fetch.bind(window);

    window.fetch = function (input, init) {
        init = init || {};
        const method = (init.method || (input instanceof Request ? input.method : 'GET')).toUpperCase();

        if (csrfToken && csrfHeader && !SAFE_METHODS.includes(method)) {
            const headers = new Headers(init.headers || (input instanceof Request ? input.headers : undefined));
            if (!headers.has(csrfHeader)) headers.set(csrfHeader, csrfToken);
            init = Object.assign({}, init, { headers: headers });
        }
        return originalFetch(input, init);
    };

    window.Amazin = window.Amazin || {};
    window.Amazin.getCurrentUserId = function () { return userId; };
})();
