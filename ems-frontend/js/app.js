let selectedCategory = "";
let currentPage = 0;
let activeEvent = null;
let activeDetailsEventId = null;
let inventoryChartInstance = null;
let cachedUpcomingEvents = [];
let appliedDiscountPercent = 0;
let appliedPromoCode = "";
let html5QrScanner = null;

// WebSocket & Seat Hold State
let stompClient = null;
let activeSubscriptions = [];
let seatHoldInterval = null;
let seatHoldSecondsLeft = 0;
let checkoutIdempotencyKey = null;

document.addEventListener("DOMContentLoaded", () => {
  const page = document.body.dataset.page;
  renderSidebar(page);

  if (page === "explore") {
    setupCategoryPills();
    loadActivePromos();
    initWebSocket();
    loadEvents(0);
  } else if (page === "bookings") {
    loadMyBookings();
  } else if (page === "dashboard") {
    loadDashboard();
  }
});

/* ---------------- AI EVENT CONCIERGE & DESCRIPTION GENERATOR ---------------- */

async function askEventFlowAi() {
  const input = document.getElementById("aiConciergeInput");
  const replyBox = document.getElementById("aiConciergeReply");
  const btn = document.getElementById("askAiBtn");

  if (!input || !replyBox) return;

  const query = input.value.trim();

  if (!query) {
    showToast("Type a question for EventFlow AI first.", true);
    return;
  }

  if (btn) btn.disabled = true;

  replyBox.style.display = "block";
  replyBox.textContent = "Thinking...";
  replyBox.style.color = "var(--text-secondary)";

  try {
    const res = await apiRequest("/ai/recommend", "POST", { query });

    // Safely display API response as plain text
    replyBox.replaceChildren();

    const label = document.createElement("strong");
    label.textContent = "EventFlow AI: ";
    label.style.color = "var(--accent-primary)";

    const responseText = document.createTextNode(
      String(res.reply ?? "")
    );

    replyBox.appendChild(label);
    replyBox.appendChild(responseText);

    replyBox.style.color = "";
  } catch (err) {
    replyBox.style.display = "none";
    showToast(err.message, true);
  } finally {
    if (btn) btn.disabled = false;
  }
}


async function generateAiEventDescription() {
  const title = document.getElementById("eTitle")?.value.trim();
  const category = document.getElementById("eCategory")?.value || "Tech";
  const venueSelect = document.getElementById("eVenueSelect");
  const venueName = venueSelect && venueSelect.selectedIndex >= 0
    ? venueSelect.options[venueSelect.selectedIndex].text.split("(")[0].trim()
    : "";

  if (!title) {
    showToast("Enter an Event Title first so AI can draft the description.", true);
    return;
  }

  const btn = document.getElementById("aiDescBtn");
  if (btn) {
    btn.disabled = true;
    btn.textContent = "Generating...";
  }

  try {
    const res = await apiRequest("/ai/generate-description", "POST", {
      title,
      category,
      venueName
    });
    document.getElementById("eDesc").value = res.description;
    showToast("AI event description generated!");
  } catch (err) {
    showToast(err.message, true);
  } finally {
    if (btn) {
      btn.disabled = false;
      btn.textContent = "✨ Generate with AI";
    }
  }
}

/* ---------------- REAL-TIME WEBSOCKET INVENTORY ---------------- */
function initWebSocket() {
  if (typeof SockJS === "undefined" || typeof Stomp === "undefined") return;
  try {
    const socket = new SockJS(WS_BASE_URL);
    stompClient = Stomp.over(socket);
    stompClient.debug = null;
    stompClient.connect({}, () => {
      if (cachedUpcomingEvents.length) {
        subscribeToVisibleEvents(cachedUpcomingEvents);
      }
    });
  } catch (_) {}
}

function subscribeToVisibleEvents(events) {
  if (!stompClient || !stompClient.connected) return;
  activeSubscriptions.forEach((sub) => sub.unsubscribe());
  activeSubscriptions = [];

  events.forEach((ev) => {
    const sub = stompClient.subscribe(`/topic/events/${ev.id}/seats`, (msg) => {
      try {
        const data = JSON.parse(msg.body);
        updateLiveCardSeats(data.eventId, data.availableSeats, ev.totalSeats || 200);
      } catch (_) {}
    });
    activeSubscriptions.push(sub);
  });
}

function updateLiveCardSeats(eventId, availableSeats, totalSeats) {
  const labelEl = document.getElementById(`seat-count-${eventId}`);
  const barEl = document.getElementById(`seat-bar-${eventId}`);
  if (labelEl) {
    labelEl.textContent = `${availableSeats} seats left`;
    labelEl.style.color = availableSeats > 0 ? "#10b981" : "#f43f5e";
  }
  if (barEl) {
    const pct = Math.min(100, Math.round((availableSeats / totalSeats) * 100));
    barEl.style.width = `${availableSeats > 0 ? Math.max(12, pct) : 0}%`;
  }
}

/* ---------------- ACTIVE PROMO OFFERS BANNER ---------------- */

async function loadActivePromos() {
  const banner = document.getElementById("activePromosBanner");
  if (!banner) return;

  try {
    const promos = await apiRequest("/promos");

    const today = new Date(new Date().toDateString());

    const valid = promos.filter(
      (p) =>
        p.active &&
        p.usedCount < p.maxUses &&
        new Date(p.expiryDate) >= today
    );

    if (!valid.length) return;

    banner.style.display = "flex";
    banner.replaceChildren();

    const heading = document.createElement("span");
    heading.style.cssText =
      "font-size:0.86rem;font-weight:600;color:#10b981;";
    heading.textContent = "Active Offers (Click to copy):";

    const offersContainer = document.createElement("div");
    offersContainer.style.cssText =
      "display:flex;gap:0.5rem;flex-wrap:wrap;";

    valid.forEach((promo) => {
      const button = document.createElement("button");

      button.type = "button";
      button.className = "btn btn-outline";
      button.style.cssText =
        "padding:0.3rem 0.65rem;font-size:0.78rem;font-family:monospace;";

      button.textContent =
        `${promo.code} • ${promo.discountPercent}% OFF`;

      button.addEventListener("click", async () => {
        try {
          await navigator.clipboard.writeText(String(promo.code));
          showToast(
            `Copied ${promo.code} (${promo.discountPercent}% OFF)`
          );
        } catch (_) {
          showToast("Unable to copy promo code.", true);
        }
      });

      offersContainer.appendChild(button);
    });

    banner.appendChild(heading);
    banner.appendChild(offersContainer);

  } catch (err) {
    console.error("Failed to load active promos:", err);
  }
}


/* ---------------- EXPLORE, DETAILS & PAGINATION ---------------- */
function setupCategoryPills() {
  document.querySelectorAll("#categoryPills .pill").forEach((pill) => {
    pill.addEventListener("click", () => {
      document.querySelectorAll("#categoryPills .pill").forEach((p) => p.classList.remove("active"));
      pill.classList.add("active");
      selectedCategory = pill.dataset.cat;
      loadEvents(0);
    });
  });
}


async function loadEvents(page = 0) {
  currentPage = page;

  const grid = document.getElementById("eventsGrid");
  if (!grid) return;

  grid.replaceChildren();

  for (let i = 0; i < 3; i++) {
    const skeleton = document.createElement("div");
    skeleton.className = "skeleton";
    grid.appendChild(skeleton);
  }

  const keyword =
    document.getElementById("searchInput")?.value.trim() || "";

  const params = new URLSearchParams({ page, size: 6 });

  if (selectedCategory) {
    params.append("category", selectedCategory);
  } else if (keyword) {
    params.append("keyword", keyword);
  }

  try {
    const pageData = await apiRequest(`/events?${params.toString()}`);
    const events = pageData.content || [];

    cachedUpcomingEvents = events;
    grid.replaceChildren();

    if (!events.length) {
      const message = document.createElement("p");
      message.style.color = "var(--text-secondary)";
      message.textContent = "No upcoming events match your filter.";
      grid.appendChild(message);

      document.getElementById("paginationControls")
        ?.replaceChildren();

      return;
    }

    events.forEach((ev) => {
      const cover = getCoverImage(ev);
      const total = Number(ev.totalSeats) || 200;
      const available = Number(ev.availableSeats) || 0;

      const seatPercent = Math.min(
        100,
        Math.round((available / total) * 100)
      );

      const hasTiers = ev.tiers && ev.tiers.length > 0;
      const priceLabel = hasTiers
        ? `From ₹${ev.ticketPrice}`
        : `₹${ev.ticketPrice}`;

      const card = document.createElement("article");
      card.className = "event-card";

      // Event banner
      const banner = document.createElement("div");
      banner.className = "card-banner";
      banner.style.cursor = "pointer";

      try {
        const imageUrl = new URL(cover);

        if (["https:", "http:"].includes(imageUrl.protocol)) {
          banner.style.backgroundImage =
            `url("${imageUrl.href.replace(/"/g, "%22")}")`;
        }
      } catch (_) {
        // Ignore invalid image URLs.
      }

      banner.addEventListener("click", () => openDetailsModal(ev));

      const badge = document.createElement("span");
      badge.className = "card-badge-float";
      badge.textContent = ev.category || "Event";
      banner.appendChild(badge);

      // Card body
      const body = document.createElement("div");
      body.className = "card-body";

      const content = document.createElement("div");

      // Event title
      const title = document.createElement("h3");
      title.className = "card-title";
      title.style.cursor = "pointer";
      title.textContent = ev.title || "Untitled Event";
      title.addEventListener("click", () => openDetailsModal(ev));

      content.appendChild(title);

      // Event metadata
      const metaList = document.createElement("div");
      metaList.className = "meta-list";

      const dateItem = document.createElement("div");
      dateItem.className = "meta-item";

      const calendarIcon = document.createElement("i");
      calendarIcon.setAttribute("data-lucide", "calendar");
      calendarIcon.style.cssText =
        "width:14px;height:14px;color:#818cf8;";

      const dateText = document.createTextNode(
        " " + new Date(ev.startTime).toLocaleString([], {
          dateStyle: "medium",
          timeStyle: "short"
        })
      );

      dateItem.append(calendarIcon, dateText);

      const venueItem = document.createElement("div");
      venueItem.className = "meta-item";

      const venueIcon = document.createElement("i");
      venueIcon.setAttribute("data-lucide", "map-pin");
      venueIcon.style.cssText =
        "width:14px;height:14px;color:#10b981;";

      const venueText = document.createTextNode(
        ` ${ev.venueName || "Venue TBA"}, ${ev.venueCity || ""}`
      );

      venueItem.append(venueIcon, venueText);

      metaList.append(dateItem, venueItem);

      // Seat availability
      const meter = document.createElement("div");
      meter.className = "seat-meter";

      const meterLabel = document.createElement("div");
      meterLabel.className = "seat-meter-label";

      const availability = document.createElement("span");
      availability.textContent = "Availability";

      const seatCount = document.createElement("strong");
      seatCount.id = `seat-count-${ev.id}`;
      seatCount.style.color =
        available > 0 ? "#10b981" : "#f43f5e";
      seatCount.textContent = `${available} seats left`;

      meterLabel.append(availability, seatCount);

      const barBackground = document.createElement("div");
      barBackground.className = "seat-bar-bg";

      const bar = document.createElement("div");
      bar.id = `seat-bar-${ev.id}`;
      bar.className = "seat-bar-fill";
      bar.style.width =
        `${available > 0 ? Math.max(12, seatPercent) : 0}%`;

      barBackground.appendChild(bar);
      meter.append(meterLabel, barBackground);

      content.append(title, metaList, meter);

      // Card footer
      const footer = document.createElement("div");
      footer.className = "card-footer";

      const price = document.createElement("div");
      price.className = "price-tag";
      price.appendChild(document.createTextNode(priceLabel + " "));

      const passLabel = document.createElement("span");
      passLabel.textContent = "/ pass";
      price.appendChild(passLabel);

      const actions = document.createElement("div");
      actions.style.cssText = "display:flex;gap:0.45rem;";

      // Details button
      const detailsBtn = document.createElement("button");
      detailsBtn.type = "button";
      detailsBtn.className = "btn btn-outline";
      detailsBtn.style.padding = "0.55rem 0.75rem";
      detailsBtn.textContent = "Details";
      detailsBtn.addEventListener("click", () => openDetailsModal(ev));

      actions.appendChild(detailsBtn);

      // Booking / waitlist button
      const actionBtn = document.createElement("button");
      actionBtn.type = "button";

      if (available > 0) {
        actionBtn.className = "btn btn-teal";
        actionBtn.textContent = "Book";
        actionBtn.addEventListener("click", () => {
          openBookingModal(ev);
        });
      } else {
        actionBtn.className = "btn btn-outline";
        actionBtn.style.cssText =
          "border-color:#f59e0b;color:#f59e0b;";
        actionBtn.textContent = "Join Waitlist";
        actionBtn.addEventListener("click", () => {
          joinEventWaitlist(ev.id);
        });
      }

      actions.appendChild(actionBtn);
      footer.append(price, actions);

      body.append(content, footer);
      card.append(banner, body);
      grid.appendChild(card);
    });

    subscribeToVisibleEvents(events);
    renderPagination(pageData);

    if (window.lucide) {
      window.lucide.createIcons();
    }

  } catch (err) {
    grid.replaceChildren();

    const errorMessage = document.createElement("p");
    errorMessage.style.color = "var(--danger)";
    errorMessage.textContent =
      err.message || "Unable to load events.";

    grid.appendChild(errorMessage);
  }
}


async function joinEventWaitlist(eventId) {
  if (!getAuth().token) return (window.location.href = "login.html");
  try {
    await apiRequest(`/events/${eventId}/waitlist?seats=1`, "POST");
    showToast("You're on the FIFO waitlist! We'll alert you the moment a seat opens.");
  } catch (err) {
    showToast(err.message, true);
  }
}

function renderPagination(pageData) {
  const container = document.getElementById("paginationControls");
  if (!container || pageData.totalPages <= 1) {
    if (container) container.innerHTML = "";
    return;
  }
  container.innerHTML = `
    <button class="btn btn-outline" ${pageData.first ? "disabled" : ""} onclick="loadEvents(${currentPage - 1})">Previous</button>
    <span style="font-size:0.88rem;color:var(--text-secondary);">Page <strong>${currentPage + 1}</strong> of ${pageData.totalPages}</span>
    <button class="btn btn-outline" ${pageData.last ? "disabled" : ""} onclick="loadEvents(${currentPage + 1})">Next</button>
  `;
}


function openDetailsModal(ev) {
  activeDetailsEventId = ev.id;

  document.getElementById("detCategory").textContent =
    ev.category || "";

  document.getElementById("detTitle").textContent =
    ev.title || "";

  document.getElementById("detOrganizer").textContent =
    `Hosted by ${ev.organizerName || "EventFlow Organizer"}`;

  document.getElementById("detTime").textContent =
    `${new Date(ev.startTime).toLocaleString([], {
      dateStyle: "medium",
      timeStyle: "short"
    })} — ${new Date(ev.endTime).toLocaleTimeString([], {
      timeStyle: "short"
    })}`;

  document.getElementById("detVenue").textContent =
    `${ev.venueName || ""}${
      ev.venueAddress ? ` (${ev.venueAddress})` : ""
    }, ${ev.venueCity || ""}`;

  document.getElementById("detDesc").textContent =
    ev.description || "Join us for an unforgettable live experience.";

  // Securely render ticket tiers
  const tiersList = document.getElementById("detTiersList");

  if (tiersList) {
    tiersList.replaceChildren();

    if (Array.isArray(ev.tiers) && ev.tiers.length > 0) {
      ev.tiers.forEach((tier) => {
        const tierElement = document.createElement("span");

        tierElement.style.cssText = `
          padding: 0.35rem 0.65rem;
          border-radius: 8px;
          font-size: 0.78rem;
          background: rgba(99,102,241,0.12);
          border: 1px solid rgba(99,102,241,0.3);
          color: var(--text-primary);
        `;

        const tierName = document.createElement("strong");
        tierName.textContent = String(tier.name ?? "Standard");

        const tierDetails = document.createTextNode(
          `: ₹${tier.price ?? 0} (${tier.availableSeats ?? 0} left)`
        );

        tierElement.append(tierName, tierDetails);
        tiersList.appendChild(tierElement);
      });
    }
  }

  // Review form visibility
  const reviewFormBox = document.getElementById("detReviewFormBox");

  if (reviewFormBox) {
    reviewFormBox.style.display =
      getAuth().token ? "block" : "none";
  }

  loadEventReviews(ev.id);

  // Securely display ticket price
  const hasTiers =
    Array.isArray(ev.tiers) && ev.tiers.length > 0;

  const priceElement = document.getElementById("detPrice");

  priceElement.replaceChildren();

  priceElement.appendChild(
    document.createTextNode(
      `${hasTiers ? "From " : ""}₹${ev.ticketPrice ?? 0} `
    )
  );

  const passLabel = document.createElement("span");
  passLabel.textContent = "/ pass";

  priceElement.appendChild(passLabel);

  // Booking and waitlist button
  const bookBtn = document.getElementById("detBookBtn");

  bookBtn.disabled = false;

  if (ev.availableSeats > 0) {
    bookBtn.className = "btn btn-teal";
    bookBtn.textContent = "Book Pass";

    bookBtn.onclick = () => {
      document.getElementById("detailsModal")
        .classList.remove("open");

      openBookingModal(ev);
    };
  } else {
    bookBtn.className = "btn btn-outline";
    bookBtn.textContent = "Join Waitlist";

    bookBtn.onclick = () => {
      document.getElementById("detailsModal")
        .classList.remove("open");

      joinEventWaitlist(ev.id);
    };
  }

  document.getElementById("detailsModal")
    .classList.add("open");

  if (window.lucide) {
    window.lucide.createIcons();
  }
}


async function loadEventReviews(eventId) {
  const summaryEl = document.getElementById("detRatingSummary");
  const listEl = document.getElementById("detReviewsList");

  if (!summaryEl || !listEl) return;

  // Safely display loading message
  const loadingMessage = document.createElement("p");
  loadingMessage.style.cssText =
    "font-size:0.8rem;color:var(--text-secondary);";
  loadingMessage.textContent = "Loading reviews...";

  listEl.replaceChildren(loadingMessage);

  try {
    const data = await apiRequest(`/events/${eventId}/reviews`);

    const totalReviews = Number(data.totalReviews) || 0;
    const averageRating = Number(data.averageRating) || 0;

    summaryEl.textContent = totalReviews > 0
      ? `★ ${averageRating} / 5 (${totalReviews} review${totalReviews > 1 ? "s" : ""})`
      : "No ratings yet";

      // Handle already-reviewed attendees
// Handle already-reviewed attendees
const reviewFormBox = document.getElementById("detReviewFormBox");
const reviewControls = document.getElementById("detReviewControls");
const alreadyReviewedMessage = document.getElementById(
  "detAlreadyReviewedMessage"
);

const isLoggedIn = Boolean(getAuth().token);
const hasReviewed = Boolean(data.hasReviewed);

if (reviewFormBox) {
  reviewFormBox.style.display = isLoggedIn ? "block" : "none";
}

if (reviewControls) {
  reviewControls.style.display =
    isLoggedIn && !hasReviewed ? "flex" : "none";
}

if (alreadyReviewedMessage) {
  alreadyReviewedMessage.style.display =
    isLoggedIn && hasReviewed ? "block" : "none";

  alreadyReviewedMessage.textContent =
    "✓ You've already reviewed this event. Thank you for your feedback!";
}


    listEl.replaceChildren();

    if (!Array.isArray(data.reviews) || !data.reviews.length) {
      const emptyMessage = document.createElement("p");

      emptyMessage.style.cssText =
        "font-size:0.8rem;color:var(--text-secondary);";

      emptyMessage.textContent =
        "No reviews yet. Be the first verified attendee to rate this event!";

      listEl.appendChild(emptyMessage);
      return;
    }

    // Safely create review cards
    data.reviews.forEach((review) => {
      const card = document.createElement("div");

      card.style.cssText = `
        padding: 0.55rem 0.7rem;
        border-radius: 8px;
        background: rgba(255,255,255,0.03);
        border: 1px solid var(--border-subtle);
      `;

      const header = document.createElement("div");

      header.style.cssText = `
        display: flex;
        justify-content: space-between;
        align-items: center;
        font-size: 0.78rem;
      `;

      const reviewer = document.createElement("strong");

      // Never interpret reviewer names as HTML
      reviewer.textContent = String(
        review.reviewerName ?? "Anonymous"
      );

      const rating = document.createElement("span");

      rating.style.cssText =
        "color:#f59e0b;font-weight:700;";

      const ratingValue = Math.max(
        0,
        Math.min(5, Math.floor(Number(review.rating) || 0))
      );

      rating.textContent =
        "★".repeat(ratingValue) +
        "☆".repeat(5 - ratingValue);

      header.append(reviewer, rating);
      card.appendChild(header);

      // Safely display review comment
      if (review.comment) {
        const comment = document.createElement("p");

        comment.style.cssText = `
          font-size: 0.82rem;
          color: var(--text-secondary);
          margin-top: 0.25rem;
        `;

        comment.textContent = String(review.comment);

        card.appendChild(comment);
      }

      listEl.appendChild(card);
    });

  } catch (err) {
    listEl.replaceChildren();

    console.error("Failed to load event reviews:", err);
  }
}


async function submitEventReview() {
  if (!activeDetailsEventId) return;
  const rating = parseInt(document.getElementById("reviewRatingSelect").value, 10);
  const comment = document.getElementById("reviewCommentInput").value.trim();

  try {
    await apiRequest(`/events/${activeDetailsEventId}/reviews`, "POST", { rating, comment });
    document.getElementById("reviewCommentInput").value = "";
    showToast("Thank you! Your verified review has been posted.");
    loadEventReviews(activeDetailsEventId);
  } catch (err) {
    showToast(err.message, true);
  }
}


async function openBookingModal(ev) {
  if (!getAuth().token) {
    return (window.location.href = "login.html");
  }

  activeEvent = ev;
  appliedDiscountPercent = 0;
  appliedPromoCode = "";

  checkoutIdempotencyKey =
    typeof crypto !== "undefined" && crypto.randomUUID
      ? crypto.randomUUID()
      : `idem-${Date.now()}-${Math.random().toString(36).slice(2)}`;

  const promoInput = document.getElementById("promoCodeInput");
  const promoMsg = document.getElementById("promoStatusMsg");

  if (promoInput) promoInput.value = "";
  if (promoMsg) promoMsg.textContent = "";

  const tierGroup = document.getElementById("tierSelectGroup");
  const tierSelect = document.getElementById("tierSelect");

  if (tierGroup && tierSelect) {
    tierSelect.replaceChildren();

    if (Array.isArray(ev.tiers) && ev.tiers.length > 0) {
      tierGroup.style.display = "block";

      ev.tiers.forEach((tier) => {
        const option = document.createElement("option");

        option.value = String(tier.id ?? "");
        option.dataset.price = String(tier.price ?? 0);
        option.disabled = Number(tier.availableSeats) === 0;

        option.textContent =
          `${tier.name || "Standard"} — ₹${tier.price ?? 0} ` +
          `(${tier.availableSeats ?? 0} left)`;

        tierSelect.appendChild(option);
      });
    } else {
      tierGroup.style.display = "none";
    }
  }

  document.getElementById("modalEventTitle").textContent =
    ev.title || "Event Booking";

  document.getElementById("seatCountInput").value = 1;
  document.getElementById("bookingFormSection").style.display = "block";
  document.getElementById("receiptSection").style.display = "none";

  updateModalTotal();

  document.getElementById("bookingModal").classList.add("open");

  if (window.lucide) {
    window.lucide.createIcons();
  }

  await requestSeatHold();
}


async function requestSeatHold() {
  if (!activeEvent) return;
  const qty = parseInt(document.getElementById("seatCountInput").value || "1", 10);
  const tierSelect = document.getElementById("tierSelect");
  const tierId = tierSelect && tierSelect.value ? tierSelect.value : "";

  try {
    const query = new URLSearchParams({ seatCount: qty });
    if (tierId) query.append("tierId", tierId);
    await apiRequest(`/events/${activeEvent.id}/hold?${query.toString()}`, "POST");
    startSeatHoldTimer(300);
  } catch (err) {
    showToast(err.message, true);
  }
}

function startSeatHoldTimer(seconds) {
  clearInterval(seatHoldInterval);
  seatHoldSecondsLeft = seconds;
  const badge = document.getElementById("seatHoldTimerBadge");
  const clock = document.getElementById("seatHoldCountdown");
  if (badge) badge.style.display = "flex";

  const tick = () => {
    const mins = String(Math.floor(seatHoldSecondsLeft / 60)).padStart(2, "0");
    const secs = String(seatHoldSecondsLeft % 60).padStart(2, "0");
    if (clock) clock.textContent = `${mins}:${secs}`;
    if (seatHoldSecondsLeft <= 0) {
      clearInterval(seatHoldInterval);
      if (badge) badge.style.display = "none";
      showToast("Your 5-minute seat hold expired.", true);
      closeModal(true);
    }
    seatHoldSecondsLeft--;
  };
  tick();
  seatHoldInterval = setInterval(tick, 1000);
}

async function closeModal(skipRelease = false) {
  clearInterval(seatHoldInterval);
  const badge = document.getElementById("seatHoldTimerBadge");
  if (badge) badge.style.display = "none";

  const receiptVisible = document.getElementById("receiptSection")?.style.display === "block";
  if (activeEvent && !skipRelease && !receiptVisible) {
    try {
      await apiRequest(`/events/${activeEvent.id}/hold`, "DELETE");
    } catch (_) {}
  }
  document.getElementById("bookingModal").classList.remove("open");
}

function onTierOrQtyChange() {
  updateModalTotal();
  requestSeatHold();
}

async function applyPromoCode() {
  const input = document.getElementById("promoCodeInput");
  const msg = document.getElementById("promoStatusMsg");
  if (!input || !msg) return;

  const code = input.value.trim().toUpperCase();
  if (!code) return;

  try {
    const res = await apiRequest(`/promos/validate?code=${encodeURIComponent(code)}`);
    appliedDiscountPercent = res.discountPercent;
    appliedPromoCode = res.code;
    msg.style.color = "#10b981";
    msg.textContent = `Applied ${res.code} (${res.discountPercent}% OFF)`;
    updateModalTotal();
  } catch (err) {
    appliedDiscountPercent = 0;
    appliedPromoCode = "";
    msg.style.color = "#f43f5e";
    msg.textContent = err.message;
    updateModalTotal();
  }
}

function getSelectedUnitPrice() {
  const tierSelect = document.getElementById("tierSelect");
  if (tierSelect && tierSelect.options.length > 0 && tierSelect.selectedIndex >= 0) {
    const selectedOpt = tierSelect.options[tierSelect.selectedIndex];
    if (selectedOpt && selectedOpt.dataset.price) {
      return parseFloat(selectedOpt.dataset.price);
    }
  }
  return activeEvent.ticketPrice;
}

function updateModalTotal() {
  const qty = parseInt(document.getElementById("seatCountInput").value || "1", 10);
  const unitPrice = getSelectedUnitPrice();
  document.getElementById("modalEventMeta").textContent = `${activeEvent.venueName}, ${activeEvent.venueCity} • ₹${unitPrice} per ticket`;

  const gross = unitPrice * qty;
  const finalAmount = gross - (gross * appliedDiscountPercent) / 100;
  document.getElementById("modalTotalAmount").textContent = `₹${finalAmount.toFixed(2)}`;
}

async function confirmBooking() {
  const btn = document.getElementById("confirmBookingBtn");
  if (btn) btn.disabled = true;

  const seatCount = parseInt(document.getElementById("seatCountInput").value, 10);
  const tierSelect = document.getElementById("tierSelect");
  const tierId = tierSelect && tierSelect.value ? parseInt(tierSelect.value, 10) : null;

  try {
    const booking = await apiRequest(
      "/bookings",
      "POST",
      {
        eventId: activeEvent.id,
        tierId,
        seatCount,
        promoCode: appliedPromoCode || null,
      },
      { "Idempotency-Key": checkoutIdempotencyKey }
    );

    clearInterval(seatHoldInterval);
    const badge = document.getElementById("seatHoldTimerBadge");
    if (badge) badge.style.display = "none";

    document.getElementById("bookingFormSection").style.display = "none";
    document.getElementById("receiptSection").style.display = "block";
    document.getElementById("receiptRef").textContent = booking.bookingReference;
    const tierInfo = booking.tierName ? ` • ${booking.tierName}` : "";
    document.getElementById("receiptDetails").textContent = `${booking.eventTitle}${tierInfo} • ${booking.seatCount} Pass(es) • Paid ₹${booking.totalAmount}`;
    const payEl = document.getElementById("receiptPaymentId");
    if (payEl && booking.paymentId) {
      payEl.textContent = `Transaction ID: ${booking.paymentId}`;
    }
    document.getElementById("receiptQr").src = `https://api.qrserver.com/v1/create-qr-code/?size=150x150&data=${booking.bookingReference}`;
    showToast("Tickets booked! Your QR pass is ready.");
    loadEvents(currentPage);
    if (typeof loadNotificationBadge === "function") {
      setTimeout(loadNotificationBadge, 600);
    }
  } catch (err) {
    showToast(err.message, true);
  } finally {
    if (btn) btn.disabled = false;
  }
}

/* ---------------- AUTH ---------------- */
function switchAuthTab(tab) {
  const isLogin = tab === "login";
  document.getElementById("loginForm").style.display = isLogin ? "block" : "none";
  document.getElementById("registerForm").style.display = isLogin ? "none" : "block";
  document.getElementById("tabLogin").className = isLogin ? "btn btn-primary" : "btn btn-outline";
  document.getElementById("tabRegister").className = !isLogin ? "btn btn-primary" : "btn btn-outline";

  const container = document.querySelector(".auth-container");
  const card = document.querySelector(".auth-card");
  if (container && card) {
    container.classList.toggle("register-mode", !isLogin);
    card.classList.toggle("register-mode", !isLogin);
  }
}

async function handleLogin(e) {
  e.preventDefault();
  try {
    const data = await apiRequest("/auth/login", "POST", {
      email: document.getElementById("loginEmail").value,
      password: document.getElementById("loginPassword").value,
    });
    saveAuth(data);
    window.location.href = data.role === "ROLE_ORGANIZER" ? "dashboard.html" : "index.html";
  } catch (err) {
    showToast(err.message, true);
  }
}


async function handleRegister(e) {
  e.preventDefault();

  try {
    const data = await apiRequest("/auth/register", "POST", {
      name: document.getElementById("regName").value.trim(),
      email: document.getElementById("regEmail").value.trim(),
      password: document.getElementById("regPassword").value,
    });

    saveAuth(data);

    window.location.href = "index.html";

  } catch (err) {
    showToast(err.message, true);
  }
}


/* ---------------- MY TICKETS ---------------- */

async function loadMyBookings() {
  if (!getAuth().token) {
    return (window.location.href = "login.html");
  }

  const grid = document.getElementById("bookingsGrid");

  if (!grid) return;

  grid.replaceChildren();

  const skeleton1 = document.createElement("div");
  skeleton1.className = "skeleton";

  const skeleton2 = document.createElement("div");
  skeleton2.className = "skeleton";

  grid.append(skeleton1, skeleton2);

  // Safe DOM helper functions
  const createElement = (tag, className = "", text = "") => {
    const element = document.createElement(tag);

    if (className) element.className = className;
    if (text !== "") element.textContent = String(text);

    return element;
  };

  const createIcon = (name, style = "") => {
    const element = document.createElement("i");
    element.setAttribute("data-lucide", name);

    if (style) element.style.cssText = style;

    return element;
  };

  const createButton = (text, className, style, handler, iconName = null) => {
    const button = createElement("button", className);
    button.type = "button";
    button.style.cssText = style;

    if (iconName) {
      button.appendChild(createIcon(iconName, "width:14px;height:14px;"));
    }

    button.appendChild(document.createTextNode(text));
    button.addEventListener("click", handler);

    return button;
  };

  try {
    const bookings = await apiRequest("/bookings/my-bookings");

    grid.replaceChildren();

    if (!bookings.length) {
      const emptyMessage = createElement(
        "p",
        "",
        "No tickets booked yet. Explore upcoming events to reserve your pass!"
      );

      emptyMessage.style.color = "var(--text-secondary)";
      grid.appendChild(emptyMessage);
      return;
    }

    bookings.forEach((b) => {
      let badgeBg = "rgba(244,63,94,0.16)";
      let badgeColor = "#f43f5e";
      let footer;

      const bookingId = b.id;
      const bookingReference = b.bookingReference ?? "";

      const ticketCard = createElement("div", "ticket-card");

      // Header
      const header = createElement("div");
      header.style.cssText = `
        display:flex;
        justify-content:space-between;
        align-items:center;
        gap:0.5rem;
      `;

      const reference = createElement("span", "", bookingReference);
      reference.style.cssText = `
        font-family:monospace;
        font-weight:700;
        color:var(--accent-primary);
        font-size:0.95rem;
      `;

      const badges = createElement("div");
      badges.style.cssText = `
        display:flex;
        align-items:center;
        gap:0.4rem;
      `;

      if (b.tierName) {
        const tierBadge = createElement("span", "", b.tierName);

        tierBadge.style.cssText = `
          font-size:0.74rem;
          padding:0.15rem 0.5rem;
          border-radius:6px;
          background:rgba(99,102,241,0.14);
          color:var(--accent-primary);
          font-weight:600;
        `;

        badges.appendChild(tierBadge);
      }

      const status = createElement(
        "span",
        "",
        String(b.status ?? "UNKNOWN").replace("_", " ")
      );

      status.style.cssText = `
        padding:0.25rem 0.65rem;
        border-radius:999px;
        font-size:0.72rem;
        font-weight:700;
        background:${badgeBg};
        color:${badgeColor};
      `;

      if (b.status === "CONFIRMED") {
        badgeBg = "rgba(16,185,129,0.16)";
        badgeColor = "#10b981";
      } else if (b.status === "CHECKED_IN") {
        badgeBg = "rgba(99,102,241,0.16)";
        badgeColor = "#6366f1";
      }

      status.style.background = badgeBg;
      status.style.color = badgeColor;

      badges.append(status);
      header.append(reference, badges);

      // Event information
      const eventInfo = createElement("div");

      const eventTitle = createElement(
        "h3",
        "",
        b.eventTitle ?? ""
      );

      eventTitle.style.cssText = `
        font-size:1.15rem;
        margin-bottom:0.45rem;
      `;

      const metaList = createElement("div", "meta-list");

      const dateItem = createElement("div", "meta-item");
      dateItem.appendChild(createIcon("calendar", "width:14px;height:14px;"));

      const eventDate = new Date(b.eventStartTime);
      const dateText = document.createTextNode(
        isNaN(eventDate.getTime())
          ? "Date unavailable"
          : eventDate.toLocaleString([], {
              dateStyle: "medium",
              timeStyle: "short"
            })
      );

      dateItem.appendChild(dateText);

      const venueItem = createElement("div", "meta-item");
      venueItem.appendChild(createIcon("map-pin", "width:14px;height:14px;"));
      venueItem.appendChild(
        document.createTextNode(String(b.venueName ?? ""))
      );

      const seatsItem = createElement("div", "meta-item");
      seatsItem.appendChild(createIcon("users", "width:14px;height:14px;"));

      seatsItem.appendChild(
        document.createTextNode(`${b.seatCount ?? 0} Pass(es) • Paid ₹`)
      );

      const amount = createElement("strong", "", b.totalAmount ?? 0);
      seatsItem.appendChild(amount);

      metaList.append(dateItem, venueItem, seatsItem);
      eventInfo.append(eventTitle, metaList);

      // Ticket footer
      if (b.status === "CONFIRMED") {
        footer = createElement("div");

        footer.style.cssText = `
          display:flex;
          align-items:center;
          justify-content:space-between;
          gap:0.75rem;
        `;

        const qrImage = createElement("img");

        qrImage.src =
          "https://api.qrserver.com/v1/create-qr-code/?size=90x90&data=" +
          encodeURIComponent(bookingReference);

        qrImage.alt = "QR Pass";

        qrImage.style.cssText = `
          background:#fff;
          padding:5px;
          border-radius:10px;
          border:1px solid var(--border-subtle);
        `;

        const actions = createElement("div");

        actions.style.cssText = `
          display:flex;
          flex-direction:column;
          gap:0.35rem;
        `;

        actions.append(
          createButton(
            "Download PDF",
            "btn btn-teal",
            "padding:0.38rem 0.85rem;font-size:0.78rem;",
            () => downloadPdfTicket(bookingId, bookingReference)
          ),

          createButton(
            "Add to Calendar (.ics)",
            "btn btn-outline",
            "padding:0.38rem 0.85rem;font-size:0.78rem;",
            () => downloadCalendarInvite(bookingId, bookingReference)
          )
        );

        const actionRow = createElement("div");
        actionRow.style.cssText = "display:flex;gap:0.35rem;";

        actionRow.append(
          createButton(
            "Print",
            "btn btn-outline",
            "flex:1;padding:0.38rem 0.55rem;font-size:0.76rem;",
            (event) => printTicket(event.currentTarget)
          ),

          createButton(
            "Cancel",
            "btn btn-danger",
            "flex:1;padding:0.38rem 0.55rem;font-size:0.76rem;",
            () => cancelBooking(bookingId)
          )
        );

        actions.appendChild(actionRow);
        footer.append(qrImage, actions);

      } else if (b.status === "CHECKED_IN") {
        footer = createElement("div");

        footer.style.cssText = `
          display:flex;
          align-items:center;
          justify-content:space-between;
          gap:0.5rem;
          flex-wrap:wrap;
        `;

        const verified = createElement("div");
        verified.style.cssText = `
          display:flex;
          align-items:center;
          gap:0.45rem;
          color:#6366f1;
          font-size:0.84rem;
          font-weight:600;
        `;

        verified.append(
          createIcon("badge-check", "width:17px;height:17px;"),
          document.createTextNode("Pass verified & checked in")
        );

        const actions = createElement("div");
        actions.style.cssText = "display:flex;align-items:center;gap:0.4rem;";

        actions.append(
          createButton(
            "PDF",
            "btn btn-outline",
            "padding:0.4rem 0.75rem;font-size:0.78rem;",
            () => downloadPdfTicket(bookingId, bookingReference)
          ),

          createButton(
            "Delete",
            "btn btn-danger",
            "padding:0.4rem 0.75rem;font-size:0.78rem;",
            () => deleteBooking(bookingId),
            "trash-2"
          )
        );

        footer.append(verified, actions);

      } else {
        footer = createElement("div");

        footer.style.cssText = `
          display:flex;
          align-items:center;
          justify-content:space-between;
          gap:0.75rem;
        `;

        const cancelledMessage = createElement(
          "p",
          "",
          "This pass was cancelled and seats were released."
        );

        cancelledMessage.style.cssText = `
          color:var(--text-muted);
          font-size:0.82rem;
          margin:0;
        `;

        const deleteButton = createButton(
          "Delete",
          "btn btn-danger",
          "padding:0.4rem 0.75rem;font-size:0.78rem;white-space:nowrap;",
          () => deleteBooking(bookingId),
          "trash-2"
        );

        footer.append(cancelledMessage, deleteButton);
      }

      const divider = createElement("div", "ticket-divider");

      ticketCard.append(header, eventInfo, divider, footer);
      grid.appendChild(ticketCard);
    });

    if (window.lucide) {
      window.lucide.createIcons();
    }

  } catch (err) {
    grid.replaceChildren();
    showToast(err.message, true);
  }
}


function printTicket(btn) {
  const card = btn.closest(".ticket-card");
  card.id = "printableTicketArea";
  window.print();
  card.removeAttribute("id");
}

async function cancelBooking(id) {
  if (!confirm("Cancel this pass and release your seats?")) return;
  try {
    await apiRequest(`/bookings/${id}/cancel`, "PUT");
    showToast("Booking cancelled, payment marked refunded & seats released.");
    loadMyBookings();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function deleteBooking(id) {
  if (!confirm("Permanently remove this ticket from your history?")) return;
  try {
    await apiRequest(`/bookings/${id}`, "DELETE");
    showToast("Ticket removed from your list.");
    loadMyBookings();
  } catch (err) {
    showToast(err.message, true);
  }
}

/* ---------------- ORGANIZER STUDIO ---------------- */

async function loadDashboard() {
  if (!getAuth().token) {
    return (window.location.href = "login.html");
  }

  try {
    const [events, venues] = await Promise.all([
      apiRequest("/events/my-events"),
      apiRequest("/venues"),
    ]);

    const upcoming = events.filter((e) => e.status === "UPCOMING");

    const totalSeatsLeft = upcoming.reduce(
      (sum, e) => sum + e.availableSeats,
      0
    );

    const grossRevenue = events
      .filter((e) => e.status !== "CANCELLED")
      .reduce((sum, e) => {
        const sold = Math.max(
          0,
          (e.totalSeats || e.availableSeats) - e.availableSeats
        );
        return sum + sold * e.ticketPrice;
      }, 0);

    document.getElementById("statTotalEvents").textContent = events.length;
    document.getElementById("statTotalSeats").textContent = totalSeatsLeft;
    document.getElementById("statRevenue").textContent =
      `₹${grossRevenue.toLocaleString()}`;
    document.getElementById("statVenues").textContent = venues.length;

    renderInventoryChart(upcoming);

    // Safely render venue options
    const select = document.getElementById("eVenueSelect");

    if (select) {
      select.replaceChildren();

      if (venues.length) {
        venues.forEach((v) => {
          const option = document.createElement("option");

          option.value = v.id;
          option.textContent =
            `${v.name} (${v.city} • Cap ${v.maxCapacity})`;

          select.appendChild(option);
        });
      } else {
        const option = document.createElement("option");
        option.value = "";
        option.textContent = "Register a venue first";
        select.appendChild(option);
      }
    }

    // Safely render organizer event cards
    const grid = document.getElementById("organizerEventsGrid");

    if (!grid) return;

    grid.replaceChildren();

    if (!events.length) {
      const emptyMessage = document.createElement("p");

      emptyMessage.style.color = "var(--text-secondary)";
      emptyMessage.textContent =
        "No events published yet. Add a venue and launch your first event!";

      grid.appendChild(emptyMessage);
    } else {
      events.forEach((ev) => {
        const soldCount = Math.max(
          0,
          (ev.totalSeats || ev.availableSeats) - ev.availableSeats
        );

        // Event card
        const article = document.createElement("article");
        article.className = "event-card";

        // Banner
        const banner = document.createElement("div");
        banner.className = "card-banner";
        banner.style.height = "135px";
        banner.style.position = "relative";
        banner.style.overflow = "hidden";

        // Use an image element instead of interpolating a URL into HTML.
        const coverImage = document.createElement("img");
        coverImage.src = getCoverImage(ev);
        coverImage.alt = ev.title ?? "Event cover";
        coverImage.style.cssText = `
          position:absolute;
          inset:0;
          width:100%;
          height:100%;
          object-fit:cover;
        `;

        const statusBadge = document.createElement("span");
        statusBadge.className = "card-badge-float";
        statusBadge.textContent = ev.status ?? "";

        statusBadge.style.position = "relative";
        statusBadge.style.zIndex = "1";

        banner.append(coverImage, statusBadge);

        // Card body
        const body = document.createElement("div");
        body.className = "card-body";

        const info = document.createElement("div");

        const title = document.createElement("h3");
        title.className = "card-title";
        title.textContent = ev.title ?? "";

        const metaList = document.createElement("div");
        metaList.className = "meta-list";

        // Date
        const dateItem = document.createElement("div");
        dateItem.className = "meta-item";

        const dateIcon = document.createElement("i");
        dateIcon.setAttribute("data-lucide", "calendar");
        dateIcon.style.cssText = "width:14px;height:14px;";

        const eventDate = new Date(ev.startTime);

        const dateText = document.createTextNode(
          isNaN(eventDate.getTime())
            ? "Date unavailable"
            : eventDate.toLocaleString([], {
                dateStyle: "medium",
                timeStyle: "short",
              })
        );

        dateItem.append(dateIcon, dateText);

        // Venue and price
        const venueItem = document.createElement("div");
        venueItem.className = "meta-item";

        const venueIcon = document.createElement("i");
        venueIcon.setAttribute("data-lucide", "map-pin");
        venueIcon.style.cssText = "width:14px;height:14px;";

        venueItem.append(
          venueIcon,
          document.createTextNode(
            `${ev.venueName ?? ""} • ₹${ev.ticketPrice ?? 0}`
          )
        );

        // Seat information
        const seatsItem = document.createElement("div");
        seatsItem.className = "meta-item";

        const seatsIcon = document.createElement("i");
        seatsIcon.setAttribute("data-lucide", "armchair");
        seatsIcon.style.cssText = "width:14px;height:14px;color:#10b981;";

        seatsItem.append(
          seatsIcon,
          document.createTextNode(
            `${ev.availableSeats ?? 0} left (${soldCount} sold)`
          )
        );

        metaList.append(dateItem, venueItem, seatsItem);
        info.append(title, metaList);

        // Action buttons
        const actions = document.createElement("div");

        actions.style.cssText = `
          display:flex;
          gap:0.45rem;
          flex-wrap:wrap;
          margin-top:0.5rem;
        `;

        const createActionButton = (text, className, handler) => {
          const button = document.createElement("button");

          button.type = "button";
          button.className = className;
          button.style.cssText = "flex:1;padding:0.5rem;";
          button.textContent = text;
          button.addEventListener("click", handler);

          return button;
        };

        const guestsButton = createActionButton(
          "Guests",
          "btn btn-outline",
          () => openAttendeesModal(ev.id, ev.title ?? "")
        );

        actions.appendChild(guestsButton);

        if (ev.status === "UPCOMING") {
          const editButton = createActionButton(
            "Edit",
            "btn btn-outline",
            () => openEditEventModal(ev)
          );

          const cancelButton = createActionButton(
            "Cancel",
            "btn btn-danger",
            () => cancelEvent(ev.id)
          );

          actions.append(editButton, cancelButton);
        }

        body.append(info, actions);
        article.append(banner, body);
        grid.appendChild(article);
      });
    }

    if (window.lucide) {
      window.lucide.createIcons();
    }

  } catch (err) {
    showToast(err.message, true);
  }
}


function refreshChartTheme() {
  if (document.body.dataset.page === "dashboard") {
    renderInventoryChart(cachedUpcomingEvents);
  }
}

function renderInventoryChart(upcomingEvents) {
  cachedUpcomingEvents = upcomingEvents;
  const ctx = document.getElementById("inventoryChart");
  if (!ctx || !window.Chart) return;
  if (inventoryChartInstance) inventoryChartInstance.destroy();

  const isLight = document.documentElement.getAttribute("data-theme") === "light";
  const tickColor = isLight ? "#475569" : "#94a3b8";
  const gridColor = isLight ? "rgba(15, 23, 42, 0.08)" : "rgba(255, 255, 255, 0.06)";

  inventoryChartInstance = new Chart(ctx, {
    type: "bar",
    data: {
      labels: upcomingEvents.length ? upcomingEvents.map((e) => e.title) : ["No Active Events"],
      datasets: [{
        label: "Remaining Seats",
        data: upcomingEvents.length ? upcomingEvents.map((e) => e.availableSeats) : [0],
        backgroundColor: "rgba(99, 102, 241, 0.78)",
        borderColor: "#6366f1",
        borderWidth: 1,
        borderRadius: 8,
        maxBarThickness: 56
      }]
    },
    options: {
      responsive: true,
      plugins: { legend: { display: false } },
      scales: {
        x: { ticks: { color: tickColor }, grid: { display: false } },
        y: { ticks: { color: tickColor }, grid: { color: gridColor } }
      }
    }
  });
}

function openVenueModal() { document.getElementById("venueModal").classList.add("open"); }

function openPromoModal() {
  const modal = document.getElementById("promoModal");
  if (modal) modal.classList.add("open");
}

async function handleCreatePromo(e) {
  e.preventDefault();
  try {
    await apiRequest("/promos", "POST", {
      code: document.getElementById("pCode").value,
      discountPercent: parseInt(document.getElementById("pDiscount").value, 10),
      maxUses: parseInt(document.getElementById("pMaxUses").value, 10),
      expiryDate: document.getElementById("pExpiry").value,
      active: true,
    });
    document.getElementById("promoModal").classList.remove("open");
    showToast("Promo code activated!");
  } catch (err) {
    showToast(err.message, true);
  }
}

function openEventModal() {
  document.getElementById("editEventId").value = "";
  document.getElementById("eventModalHeading").textContent = "Launch New Event";
  document.getElementById("eventSubmitBtn").textContent = "Publish Live Event";
  document.getElementById("eTitle").value = "";
  document.getElementById("eImageUrl").value = "";
  document.getElementById("eStart").value = "";
  document.getElementById("eEnd").value = "";
  document.getElementById("ePrice").value = "";
  document.getElementById("eSeats").value = "";
  const tiersInput = document.getElementById("eTiers");
  if (tiersInput) tiersInput.value = "";
  document.getElementById("eDesc").value = "";
  document.getElementById("eventModal").classList.add("open");
}

function openEditEventModal(ev) {
  document.getElementById("editEventId").value = ev.id;
  document.getElementById("eventModalHeading").textContent = "Edit Event Details";
  document.getElementById("eventSubmitBtn").textContent = "Save Event Changes";
  document.getElementById("eTitle").value = ev.title;
  document.getElementById("eCategory").value = ev.category;
  if (ev.venueId) document.getElementById("eVenueSelect").value = ev.venueId;
  document.getElementById("eImageUrl").value = ev.imageUrl || "";
  document.getElementById("eStart").value = ev.startTime.slice(0, 16);
  document.getElementById("eEnd").value = ev.endTime.slice(0, 16);
  document.getElementById("ePrice").value = ev.ticketPrice;
  document.getElementById("eSeats").value = ev.totalSeats || ev.availableSeats;
  const tiersInput = document.getElementById("eTiers");
  if (tiersInput) {
    tiersInput.value = ev.tiers && ev.tiers.length
      ? ev.tiers.map((t) => `${t.name}:${t.price}:${t.totalSeats}`).join(", ")
      : "";
  }
  document.getElementById("eDesc").value = ev.description || "";
  document.getElementById("eventModal").classList.add("open");
}

function parseTiersInput(raw) {
  if (!raw || !raw.trim()) return [];
  return raw.split(",").map((chunk) => {
    const [name, price, seats] = chunk.split(":").map((s) => s.trim());
    if (!name || !price || !seats) return null;
    return {
      name,
      price: parseFloat(price),
      totalSeats: parseInt(seats, 10),
    };
  }).filter(Boolean);
}

async function handleCreateVenue(e) {
  e.preventDefault();
  try {
    await apiRequest("/venues", "POST", {
      name: document.getElementById("vName").value,
      address: document.getElementById("vAddress").value,
      city: document.getElementById("vCity").value,
      maxCapacity: parseInt(document.getElementById("vCapacity").value, 10),
    });
    document.getElementById("venueModal").classList.remove("open");
    showToast("Venue registered successfully!");
    loadDashboard();
  } catch (err) {
    showToast(err.message, true);
  }
}

async function handleSaveEvent(e) {
  e.preventDefault();
  const editId = document.getElementById("editEventId").value;
  const rawTiers = document.getElementById("eTiers")?.value || "";
  const parsedTiers = parseTiersInput(rawTiers);

  const payload = {
    title: document.getElementById("eTitle").value,
    category: document.getElementById("eCategory").value,
    venueId: parseInt(document.getElementById("eVenueSelect").value, 10),
    imageUrl: document.getElementById("eImageUrl").value,
    startTime: document.getElementById("eStart").value,
    endTime: document.getElementById("eEnd").value,
    ticketPrice: parseFloat(document.getElementById("ePrice").value),
    totalSeats: parseInt(document.getElementById("eSeats").value, 10),
    description: document.getElementById("eDesc").value,
    tiers: parsedTiers.length ? parsedTiers : null,
  };

  try {
    if (editId) {
      await apiRequest(`/events/${editId}`, "PUT", payload);
      showToast("Event updated successfully!");
    } else {
      await apiRequest("/events", "POST", payload);
      showToast("Event published live!");
    }
    document.getElementById("eventModal").classList.remove("open");
    loadDashboard();
  } catch (err) {
    showToast(err.message, true);
  }
}


async function openAttendeesModal(eventId, title) {
  const modalTitle = document.getElementById("attendeesModalTitle");
  modalTitle.textContent = `Guests — ${title}`;

  const csvBtn = document.getElementById("exportCsvBtn");

  if (csvBtn) {
    csvBtn.onclick = () => downloadGuestsCsv(eventId);
  }

  const body = document.getElementById("attendeesListBody");

  const showMessage = (message, color) => {
    body.replaceChildren();

    const paragraph = document.createElement("p");
    paragraph.style.color = color;
    paragraph.textContent = message;

    body.appendChild(paragraph);
  };

  showMessage("Loading guest list...", "var(--text-secondary)");

  document.getElementById("attendeesModal").classList.add("open");

  try {
    const list = await apiRequest(`/bookings/event/${eventId}`);

    body.replaceChildren();

    if (!list.length) {
      showMessage(
        "No tickets booked for this event yet.",
        "var(--text-secondary)"
      );
      return;
    }

    // Create attendee table
    const table = document.createElement("table");
    table.className = "attendee-table";

    // Table header
    const thead = document.createElement("thead");
    const headerRow = document.createElement("tr");

    const headers = [
      "Reference",
      "Attendee",
      "Tier",
      "Passes",
      "Paid",
      "Status"
    ];

    headers.forEach((heading) => {
      const th = document.createElement("th");
      th.textContent = heading;
      headerRow.appendChild(th);
    });

    thead.appendChild(headerRow);

    // Table body
    const tbody = document.createElement("tbody");

    list.forEach((b) => {
      const row = document.createElement("tr");

      // Booking reference
      const referenceCell = document.createElement("td");
      referenceCell.style.cssText = `
        font-family:monospace;
        font-weight:700;
        color:var(--accent-primary);
      `;
      referenceCell.textContent = b.bookingReference ?? "";

      // Attendee name
      const attendeeCell = document.createElement("td");
      attendeeCell.textContent = b.attendeeName ?? "";

      // Ticket tier
      const tierCell = document.createElement("td");
      tierCell.textContent = b.tierName || "Standard";

      // Number of passes
      const passesCell = document.createElement("td");
      passesCell.textContent = b.seatCount ?? 0;

      // Payment amount
      const paidCell = document.createElement("td");
      paidCell.textContent = `₹${b.totalAmount ?? 0}`;

      // Booking status
      const statusCell = document.createElement("td");
      const statusText = document.createElement("strong");

      statusText.textContent = String(
        b.status ?? "UNKNOWN"
      ).replace("_", " ");

      statusCell.appendChild(statusText);

      row.append(
        referenceCell,
        attendeeCell,
        tierCell,
        passesCell,
        paidCell,
        statusCell
      );

      tbody.appendChild(row);
    });

    table.append(thead, tbody);
    body.appendChild(table);

  } catch (err) {
    showMessage(err.message, "var(--danger)");
  }
}


async function downloadGuestsCsv(eventId) {
  const { token } = getAuth();
  try {
    const res = await fetch(`${API_BASE_URL}/bookings/event/${eventId}/export`, {
      headers: { Authorization: `Bearer ${token}` },
    });
    if (!res.ok) throw new Error("Failed to export CSV");
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `event-${eventId}-guests.csv`;
    a.click();
    URL.revokeObjectURL(url);
  } catch (err) {
    showToast(err.message, true);
  }
}

async function cancelEvent(id) {
  if (!confirm("Cancel this event for all attendees?")) return;
  try {
    await apiRequest(`/events/${id}/cancel`, "PUT");
    showToast("Event cancelled.");
    loadDashboard();
  } catch (err) {
    showToast(err.message, true);
  }
}

function toggleQrScanner() {
  const box = document.getElementById("qrReaderBox");
  if (!box) return;

  if (box.style.display === "block") {
    box.style.display = "none";
    if (html5QrScanner) html5QrScanner.stop().catch(() => {});
    return;
  }

  box.style.display = "block";
  html5QrScanner = new Html5Qrcode("qrReaderBox");
  html5QrScanner
    .start(
      { facingMode: "environment" },
      { fps: 10, qrbox: 220 },
      (decodedText) => {
        document.getElementById("verifyRefInput").value = decodedText.trim().toUpperCase();
        html5QrScanner.stop().catch(() => {});
        box.style.display = "none";
        handleVerifyTicket();
      }
    )
    .catch(() => {
      box.style.display = "none";
      showToast("Camera permission denied or unavailable.", true);
    });
}

async function handleVerifyTicket() {
  const input = document.getElementById("verifyRefInput");
  const ref = input.value.trim().toUpperCase();
  if (!ref) {
    showToast("Please enter a booking reference code.", true);
    return;
  }
  try {
    const res = await apiRequest(`/bookings/verify/${encodeURIComponent(ref)}`, "PUT");
    showToast(`Checked In: ${res.attendeeName} (${res.seatCount} pass(es)) for ${res.eventTitle}`);
    input.value = "";
  } catch (err) {
    showToast(err.message, true);
  }
}