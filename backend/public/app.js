'use strict';

// The Go server serves this page and the legacy API on the same origin.
// Never send a Google ID token from a staging portal to a production host.
const byId = id => document.getElementById(id);
let signupToken = '';
let signingIn = false;
function finishLogin(token, message = '') {
    sessionStorage.setItem('jdsg_token', token);
    if (message) sessionStorage.setItem('jdsg_message', message);
    localStorage.removeItem('jdsg_token');
    localStorage.removeItem('jdsg_user');
    window.location.assign('dashboard.html');
}

async function handleCredentialResponse(response) {
    if (signingIn || typeof response?.credential !== 'string') return;
    signingIn = true;
    const status = byId('login-status');
    status.textContent = 'Checking your sign-in…';
    try {
        const res = await fetch('/api/auth/google', {
            method: 'POST', headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ id_token: response.credential }), cache: 'no-store'
        });
        if (!res.ok) throw new Error();
        const data = await res.json();
        if (typeof data.token !== 'string' || !data.token.trim()) throw new Error();
        // The legacy service returns {token,user} on success and
        // {exists:false,email,name,token} for a first sign-in.
        if (data.user && typeof data.user.email === 'string') {
            finishLogin(data.token);
        } else if (data.exists === false && typeof data.email === 'string') {
            signupToken = data.token;
            byId('google-login-section').classList.add('hidden');
            byId('signup-section').classList.remove('hidden');
            byId('signup-email').textContent = data.email;
            byId('full_name').value = typeof data.name === 'string' ? data.name : '';
            byId('full_name').focus();
        } else {
            throw new Error();
        }
    } catch {
        status.textContent = 'Sign-in was not completed. Check your connection and try the Google button again.';
    } finally {
        signingIn = false;
    }
}

document.getElementById('signup-form').addEventListener('submit', async (event) => {
    event.preventDefault();
    const button = event.target.querySelector('button[type="submit"]');
    if (button.disabled || !signupToken) return;
    const status = byId('signup-status');
    const fullName = byId('full_name').value.trim();
    const role = byId('role').value;
    const phone = byId('phone').value;
    const file = byId('avatar').files[0];
    if (!fullName || !['student', 'teacher'].includes(role) || !/^\d{10}$/.test(phone)) {
        status.textContent = 'Enter your name, role and ten-digit phone number.';
        return;
    }
    if (file && (file.type !== 'image/webp' || file.size < 1 || file.size > 1000000)) {
        status.textContent = 'Choose a WebP picture no larger than 1 MB, or leave the picture empty.';
        return;
    }
    button.disabled = true;
    status.textContent = 'Saving your profile…';
    const authorization = 'Bearer ' + signupToken;
    try {
        const res = await fetch('/api/users/me', {
            method: 'PUT', headers: { 'Content-Type': 'application/json', Authorization: authorization },
            body: JSON.stringify({ full_name: fullName, role, phone }), cache: 'no-store'
        });
        if (!res.ok) throw new Error();
        let message = '';
        if (file) {
            const data = new FormData();
            data.append('avatar', file);
            try {
                const uploaded = await fetch('/api/users/me/avatar', {
                    method: 'POST', headers: { Authorization: authorization }, body: data
                });
                if (!uploaded.ok) throw new Error();
            } catch {
                message = 'Your profile was saved. Your picture could not be uploaded.';
            }
        }
        finishLogin(signupToken, message);
    } catch {
        status.textContent = 'Your profile could not be saved. Check your connection and try again.';
    } finally { button.disabled = false; }
});
