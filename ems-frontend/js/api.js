const API_BASE_URL =
  window.location.port === "5500"
    ? "http://localhost:8080/api"
    : `${window.location.origin}/api`;

const WS_BASE_URL =
  window.location.port === "5500"
    ? "http://localhost:8080/ws-ems"
    : `${window.location.origin}/ws-ems`;

/* ---------------- THEME MANAGEMENT ---------------- */
function applySavedTheme() {
  const savedTheme = localStorage.getItem("ems_theme") || "dark";
  document.documentElement.setAttribute("data-theme", savedTheme);
  return savedTheme;
}

applySavedTheme();

function toggleTheme() {
  const current = document.documentElement.getAttribute("data-theme") || "dark";
  const next = current === "dark" ? "light" : "dark";
  document.documentElement.setAttribute("data-theme", next);
  localStorage.setItem("ems_theme", next);
  renderSidebar(document.body.dataset.page);

  if (typeof refreshChartTheme === "function") {
    refreshChartTheme();
  }
}

/* ---------------- CATEGORY ARTWORK & TOAST ---------------- */
const CATEGORY_COVERS = {
  Tech: "https://images.unsplash.com/photo-1540575467063-178a50c2df87?auto=format&fit=crop&w=800&q=80",
  Concerts: "https://images.unsplash.com/photo-1459749411175-04bf5292ceea?auto=format&fit=crop&w=800&q=80",
  Workshops: "https://images.unsplash.com/photo-1517245386807-bb43f82c33c4?auto=format&fit=crop&w=800&q=80",
  Sports: "https://images.unsplash.com/photo-1461896836934-ffe607ba8211?auto=format&fit=crop&w=800&q=80",
  Default: "https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=800&q=80"
};

function getCoverImage(event) {
  if (event.imageUrl && event.imageUrl.trim().startsWith("http")) {
    return event.imageUrl.trim();
  }
  return CATEGORY_COVERS[event.category] || CATEGORY_COVERS.Default;
}

function showToast(message, isError = false) {
  let container = document.getElementById("toastContainer");
  if (!container) {
    container = document.createElement("div");
    container.id = "toastContainer";
    document.body.appendChild(container);
  }
  const toast = document.createElement("div");
  toast.className = `toast ${isError ? "error" : ""}`;
  toast.textContent = message;
  container.appendChild(toast);
  setTimeout(() => toast.remove(), 3600);
}

/* ---------------- AUTH & FETCH ---------------- */
function getAuth() {
  return {
    token: localStorage.getItem("ems_token"),
    name: localStorage.getItem("ems_name"),
    role: localStorage.getItem("ems_role"),
  };
}

function saveAuth(data) {
  localStorage.setItem("ems_token", data.token);
  localStorage.setItem("ems_name", data.name);
  localStorage.setItem("ems_role", data.role);
}

function logout() {
  localStorage.removeItem("ems_token");
  localStorage.removeItem("ems_name");
  localStorage.removeItem("ems_role");
  window.location.href = "login.html";
}

async function apiRequest(endpoint, method = "GET", body = null, extraHeaders = {}) {
  const { token } = getAuth();
  const headers = { "Content-Type": "application/json", ...extraHeaders };
  if (token) headers["Authorization"] = `Bearer ${token}`;

  const response = await fetch(`${API_BASE_URL}${endpoint}`, {
    method,
    headers,
    body: body ? JSON.stringify(body) : null,
  });

  const data = await response.json().catch(() => ({}));
  if (!response.ok) {
    throw new Error(data.message || "Request failed");
  }
  return data;
}

async function downloadPdfTicket(bookingId, bookingReference) {
  const { token } = getAuth();
  if (!token) return;
  try {
    const res = await fetch(`${API_BASE_URL}/bookings/${bookingId}/ticket.pdf`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error("Could not generate PDF pass");
    const blob = await res.blob();
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `${bookingReference || "ticket"}.pdf`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
    showToast("PDF E-Ticket downloaded!");
  } catch (err) {
    showToast(err.message, true);
  }
}

async function downloadCalendarInvite(bookingId, bookingReference) {
  const { token } = getAuth();
  if (!token) return;
  try {
    const res = await fetch(`${API_BASE_URL}/bookings/${bookingId}/calendar.ics`, {
      headers: { Authorization: `Bearer ${token}` }
    });
    if (!res.ok) throw new Error("Could not download calendar invite");
    const blob = await res.blob();
    const url = window.URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `${bookingReference || "event"}.ics`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    window.URL.revokeObjectURL(url);
    showToast("Calendar invite (.ics) downloaded!");
  } catch (err) {
    showToast(err.message, true);
  }
}

/* ---------------- NOTIFICATIONS (ASYNC EVENT LISTENER) ---------------- */

async function loadNotificationBadge() {
  if (!getAuth().token) return;

  try {
    const items = await apiRequest("/notifications");
    const unread = items.filter((n) => !n.readFlag).length;

    const badge = document.getElementById("notifCountBadge");

    if (badge) {
      badge.textContent = unread;
      badge.style.display = unread > 0 ? "inline-flex" : "none";
    }

    const listBox = document.getElementById("notifPopoverList");

    if (listBox) {
      listBox.replaceChildren();

      if (items.length) {
        items.forEach((n) => {
          const notification = document.createElement("div");

          notification.style.cssText = `
            padding: 0.55rem 0.65rem;
            border-bottom: 1px solid var(--border-subtle);
            opacity: ${n.readFlag ? "0.7" : "1"};
          `;

          const title = document.createElement("div");
          title.style.cssText = `
            font-size: 0.8rem;
            font-weight: 700;
            color: var(--accent-primary);
          `;
          title.textContent = n.title ?? "";

          const message = document.createElement("div");
          message.style.cssText = `
            font-size: 0.75rem;
            color: var(--text-secondary);
            margin-top: 0.15rem;
          `;
          message.textContent = n.message ?? "";

          notification.append(title, message);
          listBox.appendChild(notification);
        });
      } else {
        const emptyMessage = document.createElement("p");

        emptyMessage.style.cssText = `
          font-size: 0.78rem;
          color: var(--text-secondary);
          padding: 0.5rem;
        `;

        emptyMessage.textContent = "No notifications yet.";
        listBox.appendChild(emptyMessage);
      }
    }
  } catch (_) {}
}


async function toggleNotificationsPanel() {
  const panel = document.getElementById("notifPopoverPanel");
  if (!panel) return;
  const isOpen = panel.style.display === "block";
  panel.style.display = isOpen ? "none" : "block";
  if (!isOpen) {
    try {
      await apiRequest("/notifications/mark-read", "PUT");
      const badge = document.getElementById("notifCountBadge");
      if (badge) badge.style.display = "none";
    } catch (_) {}
  }
}

/* ---------------- SIDEBAR & THEME TOGGLE ---------------- */
function renderSidebar(activePage) {
  const { token, name, role } = getAuth();
  const currentTheme = document.documentElement.getAttribute("data-theme") || "dark";
  const isLight = currentTheme === "light";

  const nav = document.getElementById("sidebarNav");
  if (nav) {
    const isOrganizer = role === "ROLE_ORGANIZER" || role === "ROLE_ADMIN";
    nav.innerHTML = `
      <li>
        <a href="index.html" class="${activePage === 'explore' ? 'active' : ''}">
          <i data-lucide="compass" style="width:18px;height:18px;"></i> Explore Events
        </a>
      </li>
      ${token ? `
        <li>
          <a href="my-bookings.html" class="${activePage === 'bookings' ? 'active' : ''}">
            <i data-lucide="ticket" style="width:18px;height:18px;"></i> My Tickets
          </a>
        </li>` : ''}
      ${isOrganizer ? `
        <li>
          <a href="dashboard.html" class="${activePage === 'dashboard' ? 'active' : ''}">
            <i data-lucide="layout-dashboard" style="width:18px;height:18px;"></i> Organizer Studio
          </a>
        </li>` : ''}
    `;
  }

  const userBox = document.getElementById("userBox");
  if (userBox) {
    const themeToggleBtn = `
      <button class="btn btn-outline" style="width:100%;margin-bottom:0.75rem;justify-content:center;" onclick="toggleTheme()">
        <i data-lucide="${isLight ? 'moon' : 'sun'}" style="width:16px;height:16px;"></i>
        ${isLight ? 'Dark Mode' : 'Light Mode'}
      </button>
    `;

    if (token) {
      const initials = name ? name.split(" ").map(n => n[0]).join("").slice(0, 2).toUpperCase() : "U";
      userBox.innerHTML = `
        ${themeToggleBtn}
        <div style="position:relative;background:var(--bg-card);border:1px solid var(--border-subtle);padding:0.85rem;border-radius:14px;">
          <div id="notifPopoverPanel" style="display:none;position:absolute;bottom:105%;left:0;width:260px;max-height:240px;overflow-y:auto;background:${isLight ? '#ffffff' : '#13182b'};border:1px solid var(--border-subtle);border-radius:12px;box-shadow:0 12px 28px rgba(0,0,0,0.35);z-index:50;padding:0.35rem;">
            <div style="font-size:0.75rem;font-weight:700;padding:0.4rem 0.65rem;border-bottom:1px solid var(--border-subtle);">Activity Feed</div>
            <div id="notifPopoverList"></div>
          </div>
          <div style="display:flex;align-items:center;justify-content:space-between;gap:0.5rem;margin-bottom:0.85rem;">
            <div style="display:flex;align-items:center;gap:0.65rem;overflow:hidden;">
              <div style="width:36px;height:36px;flex-shrink:0;border-radius:10px;background:var(--accent-gradient);display:grid;place-items:center;font-weight:700;font-size:0.85rem;color:#fff;">
                ${initials}
              </div>
              <div style="overflow:hidden;">
                <div style="font-weight:600;font-size:0.9rem;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">${name}</div>
                <div style="font-size:0.72rem;color:#10b981;font-weight:600;">${role.replace('ROLE_', '')}</div>
              </div>
            </div>
            <button type="button" class="btn btn-outline" style="position:relative;padding:0.4rem 0.5rem;" onclick="toggleNotificationsPanel()" title="Notifications">
              <i data-lucide="bell" style="width:15px;height:15px;"></i>
              <span id="notifCountBadge" style="display:none;position:absolute;top:-5px;right:-5px;background:#f43f5e;color:#fff;font-size:0.65rem;font-weight:700;min-width:16px;height:16px;border-radius:999px;align-items:center;justify-content:center;padding:0 4px;">0</span>
            </button>
          </div>
          <button class="btn btn-outline" style="width:100%;padding:0.5rem;" onclick="logout()">
            <i data-lucide="log-out" style="width:15px;height:15px;"></i> Sign Out
          </button>
        </div>`;
      loadNotificationBadge();
    } else {
      userBox.innerHTML = `
        ${themeToggleBtn}
        <a href="login.html" class="btn btn-primary" style="width:100%;">
          <i data-lucide="sparkles" style="width:16px;height:16px;"></i> Sign In / Join
        </a>`;
    }
  }

  const authThemeBtn = document.getElementById("authThemeBtn");
  if (authThemeBtn) {
    authThemeBtn.innerHTML = `
      <i data-lucide="${isLight ? 'moon' : 'sun'}" style="width:15px;height:15px;"></i>
      ${isLight ? 'Dark' : 'Light'}
    `;
  }

  if (window.lucide) lucide.createIcons();
}