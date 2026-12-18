'use strict';

const collegeHosts = new Set(['jdsgcollege.edu.in', 'www.jdsgcollege.edu.in']);
function approvedUrl(value, hosts) {
    if (typeof value !== 'string') return null;
    try {
        const url = new URL(value);
        return url.protocol === 'https:' && !url.username && !url.password && !url.port && hosts.has(url.hostname)
            ? url.href : null;
    } catch { return null; }
}

function renderNotices(list, notices, doc = document) {
    if (!Array.isArray(notices)) throw new TypeError('Invalid feed');
    const rendered = doc.createDocumentFragment();
    function element(tag, css, text) {
        const node = doc.createElement(tag);
        node.className = css;
        if (typeof text === 'string') node.textContent = text;
        return node;
    }
    let count = 0;
    for (const notice of notices) {
        if (typeof notice?.title !== 'string' || !notice.title.trim()) continue;
        const url = approvedUrl(notice.url, collegeHosts);
        if (!url) continue;
        const item = element('article', 'notice-card');
        const title = element('h3', '', notice.title);
        const link = element('a', '', 'Read full notice');
        link.href = url;
        link.setAttribute('aria-label', 'Read notice: ' + notice.title);
        item.append(title);
        if (typeof notice.date === 'string' && notice.date.trim()) item.append(element('p', '', notice.date));
        item.append(link);
        rendered.append(item);
        count++;
    }
    if (notices.length && !count) throw new TypeError('No readable notices');
    if (!count) rendered.append(element('p', '', 'No notices are currently listed.'));
    list.replaceChildren(rendered);
}

function logout() {
    for (const store of [localStorage, sessionStorage]) {
        for (const key of ['jdsg_user', 'jdsg_token', 'jdsg_message']) store.removeItem(key);
    }
    window.location.replace('index.html');
}
async function loadProfile(token) {
    const get = id => document.getElementById(id);
    try {
        const response = await fetch('/api/users/me', { headers: { Authorization: 'Bearer ' + token }, cache: 'no-store' });
        if (response.status === 401 || response.status === 403) { logout(); return; }
        if (!response.ok) throw new Error();
        const user = await response.json();
        if (!user || typeof user.email !== 'string') throw new Error();
        get('profile-name').textContent = user.full_name || 'Your profile';
        get('profile-role').textContent = user.role || 'Not specified';
        get('profile-phone').textContent = user.phone || 'Not provided';
        const teacher = user.role === 'teacher';
        get('detail-label-1').textContent = teacher ? 'Department' : 'Class';
        get('detail-val-1').textContent = (teacher ? user.department : user.class) || 'Not provided';
        get('detail-label-2').textContent = teacher ? 'Designation' : 'Semester';
        get('detail-val-2').textContent = (teacher ? user.designation : user.semester) || 'Not provided';
        const avatar = approvedUrl(user.profile_pic_url, new Set(['cdn.jdsgcollege.dpdns.org', window.location.hostname]));
        if (avatar) {
            const image = get('profile-img');
            image.addEventListener('error', () => { image.src = 'profile-placeholder.svg'; }, {once:true});
            image.src = avatar;
        }
    } catch {
        get('profile-name').textContent = 'Your profile';
        get('profile-status').textContent = 'Could not load your profile. Reload the page to try again.';
    }
}
async function fetchNotifications() {
    const loading = document.getElementById('notif-loading');
    const error = document.getElementById('notif-error');
    const list = document.getElementById('notif-list');
    loading.classList.remove('hidden');
    error.classList.add('hidden');
    list.classList.add('hidden');
    try {
        const response = await fetch('/api/notifications');
        if (!response.ok) throw new Error();
        renderNotices(list, await response.json());
        list.classList.remove('hidden');
    } catch {
        error.classList.remove('hidden');
    } finally { loading.classList.add('hidden'); }
}

function startDashboard() {
    // Migrate existing sessions without reading or re-saving a cached profile.
    const token = sessionStorage.getItem('jdsg_token') || localStorage.getItem('jdsg_token');
    localStorage.removeItem('jdsg_user');
    localStorage.removeItem('jdsg_token');
    if (!token) { logout(); return; }
    sessionStorage.setItem('jdsg_token', token);
    const welcome = sessionStorage.getItem('jdsg_message');
    if (welcome) document.getElementById('profile-status').textContent = welcome;
    sessionStorage.removeItem('jdsg_message');
    loadProfile(token);
    fetchNotifications();
}
if (typeof document !== 'undefined') startDashboard();
if (typeof module !== 'undefined') module.exports = {approvedUrl, renderNotices};
// Some browsers restore a signed-out page from the back/forward cache without
// re-running scripts. Revalidate the tab's session before showing it again.
if (typeof window !== 'undefined') window.addEventListener('pageshow', event => {
    if (event.persisted) window.location.reload();
});
