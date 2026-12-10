const state = {
    flights: [],
    passengers: [],
    reservations: [],
    activeTab: "reservations",
    flightsFilter: "",
    passengersFilter: ""
};

const api = {
    async request(url, options = {}) {
        const config = {
            headers: { "Content-Type": "application/json" },
            ...options
        };
        const res = await fetch(url, config);
        if (res.status === 204) {
            return null;
        }
        const text = await res.text();
        const data = text ? JSON.parse(text) : null;
        if (!res.ok) {
            throw formatApiError(data, res.status);
        }
        return data;
    },
    getFlights: () => api.request("/api/flights?size=200&sort=departureTime,asc"),
    createFlight: (body) => api.request("/api/flights", { method: "POST", body: JSON.stringify(body) }),
    updateFlight: (id, body) => api.request(`/api/flights/${id}`, { method: "PUT", body: JSON.stringify(body) }),
    deleteFlight: (id) => api.request(`/api/flights/${id}`, { method: "DELETE" }),

    getPassengers: () => api.request("/api/passengers?size=200&sort=lastName,asc"),
    createPassenger: (body) => api.request("/api/passengers", { method: "POST", body: JSON.stringify(body) }),
    updatePassenger: (id, body) => api.request(`/api/passengers/${id}`, { method: "PUT", body: JSON.stringify(body) }),
    deletePassenger: (id) => api.request(`/api/passengers/${id}`, { method: "DELETE" }),

    getReservations: () => api.request("/api/reservations?size=500"),
    getReservation: (code) => api.request(`/api/reservations/${encodeURIComponent(code)}`),
    createReservation: (body) => api.request("/api/reservations", { method: "POST", body: JSON.stringify(body) }),
    updateReservationSeat: (code, seatNumber) => api.request(`/api/reservations/${encodeURIComponent(code)}`, {
        method: "PATCH",
        body: JSON.stringify({ seatNumber })
    }),
    cancelReservation: (code) => api.request(`/api/reservations/${encodeURIComponent(code)}`, { method: "DELETE" })
};

function formatApiError(problem, status) {
    const err = new Error(problem?.detail || problem?.title || `Request failed (${status})`);
    err.fields = problem?.errors || null;
    err.status = status;
    return err;
}

function escapeHtml(value) {
    return String(value ?? "")
        .replace(/&/g, "&amp;")
        .replace(/</g, "&lt;")
        .replace(/>/g, "&gt;")
        .replace(/"/g, "&quot;")
        .replace(/'/g, "&#39;");
}

function formatDateTime(iso) {
    if (!iso) return "-";
    const d = new Date(iso);
    if (Number.isNaN(d.getTime())) return iso;
    return d.toLocaleString("en-GB", {
        year: "numeric",
        month: "short",
        day: "2-digit",
        hour: "2-digit",
        minute: "2-digit"
    });
}

function formatDuration(minutes) {
    const h = Math.floor(minutes / 60);
    const m = minutes % 60;
    return h > 0 ? `${h}h ${m}m` : `${m}m`;
}

function toDateTimeLocalValue(iso) {
    if (!iso) return "";
    return iso.slice(0, 16);
}

function normalizeDateTimePayload(value) {
    return value && value.length === 16 ? `${value}:00` : value;
}

function defaultFutureDateTime() {
    const d = new Date(Date.now() + 7 * 24 * 60 * 60 * 1000);
    const pad = (n) => String(n).padStart(2, "0");
    return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T10:00`;
}

function showToast(message, type = "default") {
    const container = document.getElementById("toast-container");
    const toast = document.createElement("div");
    toast.className = `toast ${type === "error" ? "toast-error" : type === "success" ? "toast-success" : ""}`;
    toast.textContent = message;
    container.appendChild(toast);
    setTimeout(() => toast.remove(), 4000);
}

function getTakenSeatsForFlight(flight, excludeSeat = null) {
    const taken = new Set();
    for (const r of state.reservations) {
        if (r.flightNumber === flight.flightNumber && r.departureTime === flight.departureTime) {
            if (excludeSeat === null || r.seatNumber !== excludeSeat) {
                taken.add(r.seatNumber);
            }
        }
    }
    return taken;
}

async function refreshAll() {
    try {
        const [flightsRes, passengersRes, reservationsRes] = await Promise.all([
            api.getFlights(),
            api.getPassengers(),
            api.getReservations()
        ]);
        state.flights = flightsRes?.content ?? [];
        state.passengers = passengersRes?.content ?? [];
        state.reservations = reservationsRes?.content ?? [];
        renderAll();
    } catch (err) {
        showToast(`Failed to load data: ${err.message}`, "error");
    }
}

function renderAll() {
    renderStats();
    renderReservations();
    renderFlights();
    renderPassengers();
}

function renderStats() {
    const upcomingFlights = state.flights.filter((f) => !f.departed).length;
    const activeReservations = state.reservations.filter((r) => !r.departed).length;

    document.getElementById("count-flights").textContent = state.flights.length;
    document.getElementById("count-passengers").textContent = state.passengers.length;
    document.getElementById("count-reservations").textContent = state.reservations.length;

    document.getElementById("stat-upcoming-flights").textContent = upcomingFlights;
    document.getElementById("stat-total-flights").textContent = `${state.flights.length} total scheduled`;
    document.getElementById("stat-passengers").textContent = state.passengers.length;
    document.getElementById("stat-active-reservations").textContent = activeReservations;
    document.getElementById("stat-total-reservations").textContent = `${state.reservations.length} total bookings`;
}

function renderReservations() {
    const tbody = document.getElementById("reservations-tbody");
    const empty = document.getElementById("reservations-empty");

    if (state.reservations.length === 0) {
        tbody.innerHTML = "";
        empty.classList.remove("hidden");
        return;
    }

    empty.classList.add("hidden");
    tbody.innerHTML = state.reservations.map((r) => `
        <tr>
            <td><span class="mono code-pill">${escapeHtml(r.reservationNumber)}</span></td>
            <td><span class="mono">${escapeHtml(r.flightNumber)}</span></td>
            <td>${escapeHtml(formatDateTime(r.departureTime))}</td>
            <td><span class="mono">#${escapeHtml(r.seatNumber)}</span></td>
            <td>${escapeHtml(r.passengerFirstName)} ${escapeHtml(r.passengerLastName)}</td>
            <td>
                <div>${escapeHtml(r.passengerEmail)}</div>
                <div class="subtext">${escapeHtml(r.passengerPhone)}</div>
            </td>
            <td>
                <span class="badge ${r.departed ? "badge-departed" : "badge-upcoming"}">
                    ${r.departed ? "Departed" : "Upcoming"}
                </span>
            </td>
            <td class="col-actions">
                <button class="btn btn-ghost" data-action="change-seat" data-code="${escapeHtml(r.reservationNumber)}" ${r.departed ? "disabled" : ""}>
                    Change Seat
                </button>
                <button class="btn btn-danger-ghost" data-action="cancel-reservation" data-code="${escapeHtml(r.reservationNumber)}" ${r.departed ? "disabled" : ""}>
                    Cancel
                </button>
            </td>
        </tr>
    `).join("");
}

function renderFlights() {
    const tbody = document.getElementById("flights-tbody");
    const empty = document.getElementById("flights-empty");
    const query = state.flightsFilter.trim().toLowerCase();

    const filtered = state.flights.filter((f) => {
        if (!query) return true;
        return f.flightNumber.toLowerCase().includes(query)
            || f.departureAirport.toLowerCase().includes(query)
            || f.arrivalAirport.toLowerCase().includes(query);
    });

    if (filtered.length === 0) {
        tbody.innerHTML = "";
        empty.classList.remove("hidden");
        return;
    }

    empty.classList.add("hidden");
    tbody.innerHTML = filtered.map((f) => {
        const takenCount = getTakenSeatsForFlight(f).size;
        return `
            <tr>
                <td><span class="mono code-pill">${escapeHtml(f.flightNumber)}</span></td>
                <td>
                    <strong>${escapeHtml(f.departureAirport)}</strong>
                    <span class="route-arrow">&rarr;</span>
                    <strong>${escapeHtml(f.arrivalAirport)}</strong>
                </td>
                <td>${escapeHtml(formatDateTime(f.departureTime))}</td>
                <td>${escapeHtml(formatDuration(f.durationMinutes))}</td>
                <td>
                    <span class="badge ${f.roundTrip ? "badge-roundtrip" : "badge-oneway"}">
                        ${f.roundTrip ? "Round-trip" : "One-way"}
                    </span>
                </td>
                <td><span class="mono">${takenCount} / ${escapeHtml(f.seatCount)}</span></td>
                <td>
                    <span class="badge ${f.departed ? "badge-departed" : "badge-upcoming"}">
                        ${f.departed ? "Departed" : "Upcoming"}
                    </span>
                </td>
                <td class="col-actions">
                    <button class="btn btn-ghost" data-action="book-flight" data-id="${f.id}" ${f.departed ? "disabled" : ""}>
                        Book
                    </button>
                    <button class="btn btn-ghost" data-action="edit-flight" data-id="${f.id}">
                        Edit
                    </button>
                    <button class="btn btn-danger-ghost" data-action="delete-flight" data-id="${f.id}">
                        Delete
                    </button>
                </td>
            </tr>
        `;
    }).join("");
}

function renderPassengers() {
    const tbody = document.getElementById("passengers-tbody");
    const empty = document.getElementById("passengers-empty");
    const query = state.passengersFilter.trim().toLowerCase();

    const filtered = state.passengers.filter((p) => {
        if (!query) return true;
        return `${p.firstName} ${p.lastName}`.toLowerCase().includes(query)
            || p.email.toLowerCase().includes(query)
            || p.phone.toLowerCase().includes(query);
    });

    if (filtered.length === 0) {
        tbody.innerHTML = "";
        empty.classList.remove("hidden");
        return;
    }

    empty.classList.add("hidden");
    tbody.innerHTML = filtered.map((p) => `
        <tr>
            <td><span class="mono">#${p.id}</span></td>
            <td><strong>${escapeHtml(p.firstName)} ${escapeHtml(p.lastName)}</strong></td>
            <td>${escapeHtml(p.email)}</td>
            <td class="mono">${escapeHtml(p.phone)}</td>
            <td class="col-actions">
                <button class="btn btn-ghost" data-action="edit-passenger" data-id="${p.id}">Edit</button>
                <button class="btn btn-danger-ghost" data-action="delete-passenger" data-id="${p.id}">Delete</button>
            </td>
        </tr>
    `).join("");
}

function openModal(title, bodyHtml) {
    document.getElementById("modal-title").textContent = title;
    document.getElementById("modal-body").innerHTML = bodyHtml;
    clearModalError();
    document.getElementById("modal-backdrop").classList.remove("hidden");
}

function closeModal() {
    document.getElementById("modal-backdrop").classList.add("hidden");
    clearModalError();
}

function clearModalError() {
    const el = document.getElementById("modal-error");
    el.innerHTML = "";
    el.classList.add("hidden");
}

function showModalError(err) {
    const el = document.getElementById("modal-error");
    let html = `<div>${escapeHtml(err.message)}</div>`;
    if (err.fields && Object.keys(err.fields).length > 0) {
        html += "<ul>";
        for (const [field, msg] of Object.entries(err.fields)) {
            html += `<li><strong>${escapeHtml(field)}</strong>: ${escapeHtml(msg)}</li>`;
        }
        html += "</ul>";
    }
    el.innerHTML = html;
    el.classList.remove("hidden");
}

function renderSeatPicker(container, flight, selectedSeat, excludeSeat = null, onSelect) {
    if (!flight) {
        container.innerHTML = `<div class="subtext">Select a flight to view available seats.</div>`;
        return;
    }
    const taken = getTakenSeatsForFlight(flight, excludeSeat);
    const total = flight.seatCount;
    const buttons = [];
    for (let s = 1; s <= total; s++) {
        const isTaken = taken.has(s);
        const isSelected = Number(selectedSeat) === s;
        buttons.push(`
            <button type="button"
                    class="seat-btn ${isTaken ? "taken" : ""} ${isSelected ? "selected" : ""}"
                    data-seat="${s}"
                    ${isTaken ? "disabled" : ""}>
                ${s}
            </button>
        `);
    }

    container.innerHTML = `
        <div class="seat-legend">
            <span class="legend-item"><span class="legend-swatch swatch-free"></span>Available (${total - taken.size})</span>
            <span class="legend-item"><span class="legend-swatch swatch-selected"></span>Selected</span>
            <span class="legend-item"><span class="legend-swatch swatch-taken"></span>Taken (${taken.size})</span>
        </div>
        <div class="seat-grid">${buttons.join("")}</div>
    `;

    container.querySelector(".seat-grid").addEventListener("click", (e) => {
        const btn = e.target.closest(".seat-btn");
        if (!btn || btn.disabled) return;
        const seat = Number(btn.dataset.seat);
        container.querySelectorAll(".seat-btn.selected").forEach((b) => b.classList.remove("selected"));
        btn.classList.add("selected");
        onSelect(seat);
    });
}

function openFlightModal(flight = null) {
    const isEdit = Boolean(flight);
    openModal(isEdit ? `Edit Flight ${flight.flightNumber}` : "Add Flight", `
        <form id="flight-form">
            <div class="form-grid">
                <div class="form-field">
                    <label for="f-number">Flight Number</label>
                    <input id="f-number" type="text" required placeholder="LO281" value="${escapeHtml(flight?.flightNumber ?? "")}">
                </div>
                <div class="form-field">
                    <label for="f-departure-time">Departure Time</label>
                    <input id="f-departure-time" type="datetime-local" required value="${escapeHtml(isEdit ? toDateTimeLocalValue(flight.departureTime) : defaultFutureDateTime())}">
                </div>
                <div class="form-field">
                    <label for="f-departure">Departure Airport</label>
                    <input id="f-departure" type="text" required placeholder="Warszawa (WAW)" value="${escapeHtml(flight?.departureAirport ?? "")}">
                </div>
                <div class="form-field">
                    <label for="f-arrival">Arrival Airport</label>
                    <input id="f-arrival" type="text" required placeholder="Londyn (LHR)" value="${escapeHtml(flight?.arrivalAirport ?? "")}">
                </div>
                <div class="form-field">
                    <label for="f-duration">Duration (minutes)</label>
                    <input id="f-duration" type="number" min="1" required value="${escapeHtml(flight?.durationMinutes ?? 120)}">
                </div>
                <div class="form-field">
                    <label for="f-seats">Seat Count</label>
                    <input id="f-seats" type="number" min="1" required value="${escapeHtml(flight?.seatCount ?? 180)}">
                </div>
                <div class="form-field full">
                    <label class="checkbox-row">
                        <input id="f-roundtrip" type="checkbox" ${flight?.roundTrip ? "checked" : ""}>
                        <span>Round-trip flight (includes return)</span>
                    </label>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-close-modal>Cancel</button>
                <button type="submit" class="btn btn-primary">${isEdit ? "Save Changes" : "Create Flight"}</button>
            </div>
        </form>
    `);

    document.getElementById("flight-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        clearModalError();
        const payload = {
            flightNumber: document.getElementById("f-number").value.trim().toUpperCase(),
            departureAirport: document.getElementById("f-departure").value.trim(),
            arrivalAirport: document.getElementById("f-arrival").value.trim(),
            departureTime: normalizeDateTimePayload(document.getElementById("f-departure-time").value),
            durationMinutes: Number(document.getElementById("f-duration").value),
            roundTrip: document.getElementById("f-roundtrip").checked,
            seatCount: Number(document.getElementById("f-seats").value)
        };
        try {
            if (isEdit) {
                await api.updateFlight(flight.id, payload);
                showToast(`Flight ${payload.flightNumber} updated.`, "success");
            } else {
                await api.createFlight(payload);
                showToast(`Flight ${payload.flightNumber} created.`, "success");
            }
            closeModal();
            await refreshAll();
        } catch (err) {
            showModalError(err);
        }
    });
}

function openPassengerModal(passenger = null) {
    const isEdit = Boolean(passenger);
    openModal(isEdit ? `Edit Passenger #${passenger.id}` : "Add Passenger", `
        <form id="passenger-form">
            <div class="form-grid">
                <div class="form-field">
                    <label for="p-first">First Name</label>
                    <input id="p-first" type="text" required value="${escapeHtml(passenger?.firstName ?? "")}">
                </div>
                <div class="form-field">
                    <label for="p-last">Last Name</label>
                    <input id="p-last" type="text" required value="${escapeHtml(passenger?.lastName ?? "")}">
                </div>
                <div class="form-field full">
                    <label for="p-email">Email</label>
                    <input id="p-email" type="email" required placeholder="jan.kowalski@example.com" value="${escapeHtml(passenger?.email ?? "")}">
                </div>
                <div class="form-field full">
                    <label for="p-phone">Phone</label>
                    <input id="p-phone" type="tel" required placeholder="+48600100200" value="${escapeHtml(passenger?.phone ?? "")}">
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-close-modal>Cancel</button>
                <button type="submit" class="btn btn-primary">${isEdit ? "Save Changes" : "Create Passenger"}</button>
            </div>
        </form>
    `);

    document.getElementById("passenger-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        clearModalError();
        const payload = {
            firstName: document.getElementById("p-first").value.trim(),
            lastName: document.getElementById("p-last").value.trim(),
            email: document.getElementById("p-email").value.trim(),
            phone: document.getElementById("p-phone").value.trim()
        };
        try {
            if (isEdit) {
                await api.updatePassenger(passenger.id, payload);
                showToast("Passenger updated.", "success");
            } else {
                await api.createPassenger(payload);
                showToast("Passenger created.", "success");
            }
            closeModal();
            await refreshAll();
        } catch (err) {
            showModalError(err);
        }
    });
}

function openCreateReservationModal(preselectedFlightId = null) {
    const upcomingFlights = state.flights.filter((f) => !f.departed);
    if (upcomingFlights.length === 0) {
        showToast("Add an upcoming flight before creating a reservation.", "error");
        return;
    }
    if (state.passengers.length === 0) {
        showToast("Add a passenger before creating a reservation.", "error");
        return;
    }

    const initialFlightId = preselectedFlightId ?? upcomingFlights[0].id;

    openModal("New Reservation", `
        <form id="reservation-form">
            <div class="form-grid">
                <div class="form-field full">
                    <label for="r-flight">Flight</label>
                    <select id="r-flight" required>
                        ${upcomingFlights.map((f) => `
                            <option value="${f.id}" ${Number(f.id) === Number(initialFlightId) ? "selected" : ""}>
                                ${escapeHtml(f.flightNumber)} — ${escapeHtml(f.departureAirport)} → ${escapeHtml(f.arrivalAirport)} (${escapeHtml(formatDateTime(f.departureTime))})
                            </option>
                        `).join("")}
                    </select>
                </div>
                <div class="form-field full">
                    <label for="r-passenger">Passenger</label>
                    <select id="r-passenger" required>
                        ${state.passengers.map((p) => `
                            <option value="${p.id}">
                                ${escapeHtml(p.firstName)} ${escapeHtml(p.lastName)} (${escapeHtml(p.email)})
                            </option>
                        `).join("")}
                    </select>
                </div>
                <div class="form-field full">
                    <label for="r-seat">Seat Number</label>
                    <input id="r-seat" type="number" min="1" required placeholder="Pick a seat below or type a number">
                </div>
                <div class="form-field full">
                    <div id="r-seat-picker" class="seat-picker-wrap"></div>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-close-modal>Cancel</button>
                <button type="submit" class="btn btn-primary">Confirm Reservation</button>
            </div>
        </form>
    `);

    const flightSelect = document.getElementById("r-flight");
    const seatInput = document.getElementById("r-seat");
    const pickerEl = document.getElementById("r-seat-picker");

    function updatePicker() {
        const flight = state.flights.find((f) => f.id === Number(flightSelect.value));
        if (flight) {
            seatInput.max = flight.seatCount;
            const taken = getTakenSeatsForFlight(flight);
            if (!seatInput.value || taken.has(Number(seatInput.value)) || Number(seatInput.value) > flight.seatCount) {
                let firstFree = "";
                for (let s = 1; s <= flight.seatCount; s++) {
                    if (!taken.has(s)) {
                        firstFree = s;
                        break;
                    }
                }
                seatInput.value = firstFree;
            }
        }
        renderSeatPicker(pickerEl, flight, seatInput.value, null, (seat) => {
            seatInput.value = seat;
        });
    }

    flightSelect.addEventListener("change", () => {
        seatInput.value = "";
        updatePicker();
    });

    seatInput.addEventListener("input", () => {
        const flight = state.flights.find((f) => f.id === Number(flightSelect.value));
        renderSeatPicker(pickerEl, flight, seatInput.value, null, (seat) => {
            seatInput.value = seat;
        });
    });

    updatePicker();

    document.getElementById("reservation-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        clearModalError();
        const payload = {
            flightId: Number(flightSelect.value),
            passengerId: Number(document.getElementById("r-passenger").value),
            seatNumber: Number(seatInput.value)
        };
        try {
            const created = await api.createReservation(payload);
            closeModal();
            showToast(`Reservation ${created.reservationNumber} confirmed! Confirmation email sent to Mailpit.`, "success");
            await refreshAll();
        } catch (err) {
            showModalError(err);
        }
    });
}

function openChangeSeatModal(reservation) {
    const flight = state.flights.find(
        (f) => f.flightNumber === reservation.flightNumber && f.departureTime === reservation.departureTime
    );

    openModal(`Change Seat — ${reservation.reservationNumber}`, `
        <form id="change-seat-form">
            <div class="form-grid">
                <div class="form-field full">
                    <div class="subtext">
                        Flight <strong>${escapeHtml(reservation.flightNumber)}</strong> &middot;
                        ${escapeHtml(reservation.passengerFirstName)} ${escapeHtml(reservation.passengerLastName)} &middot;
                        Current seat <strong>#${reservation.seatNumber}</strong>
                    </div>
                </div>
                <div class="form-field full">
                    <label for="cs-seat">New Seat Number</label>
                    <input id="cs-seat" type="number" min="1" ${flight ? `max="${flight.seatCount}"` : ""} required value="${reservation.seatNumber}">
                </div>
                <div class="form-field full">
                    <div id="cs-seat-picker" class="seat-picker-wrap"></div>
                </div>
            </div>
            <div class="modal-footer">
                <button type="button" class="btn btn-secondary" data-close-modal>Cancel</button>
                <button type="submit" class="btn btn-primary">Update Seat</button>
            </div>
        </form>
    `);

    const seatInput = document.getElementById("cs-seat");
    const pickerEl = document.getElementById("cs-seat-picker");

    const syncPicker = () => {
        renderSeatPicker(pickerEl, flight, seatInput.value, reservation.seatNumber, (seat) => {
            seatInput.value = seat;
        });
    };

    seatInput.addEventListener("input", syncPicker);
    syncPicker();

    document.getElementById("change-seat-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        clearModalError();
        try {
            const updated = await api.updateReservationSeat(reservation.reservationNumber, Number(seatInput.value));
            closeModal();
            showToast(`Reservation ${updated.reservationNumber} moved to seat #${updated.seatNumber}.`, "success");
            await refreshAll();
        } catch (err) {
            showModalError(err);
        }
    });
}

function showLookupBanner(reservation) {
    const banner = document.getElementById("lookup-result");
    banner.innerHTML = `
        <div>
            <span class="mono code-pill">${escapeHtml(reservation.reservationNumber)}</span>
            &nbsp;<strong>${escapeHtml(reservation.flightNumber)}</strong>
            &middot; Seat <strong>#${escapeHtml(reservation.seatNumber)}</strong>
            &middot; ${escapeHtml(reservation.passengerFirstName)} ${escapeHtml(reservation.passengerLastName)} (${escapeHtml(reservation.passengerEmail)})
            &middot; ${escapeHtml(formatDateTime(reservation.departureTime))}
            &nbsp;<span class="badge ${reservation.departed ? "badge-departed" : "badge-upcoming"}">${reservation.departed ? "Departed" : "Upcoming"}</span>
        </div>
        <button type="button" class="btn btn-secondary" id="lookup-dismiss">Clear</button>
    `;
    banner.classList.remove("hidden");
    document.getElementById("lookup-dismiss").addEventListener("click", () => {
        banner.classList.add("hidden");
        document.getElementById("reservation-lookup-input").value = "";
    });
}

function switchTab(tabName) {
    state.activeTab = tabName;
    document.querySelectorAll(".nav-tab").forEach((btn) => {
        const active = btn.dataset.tab === tabName;
        btn.classList.toggle("active", active);
        btn.setAttribute("aria-selected", String(active));
    });
    document.querySelectorAll(".tab-panel").forEach((panel) => {
        panel.classList.toggle("active", panel.id === `tab-${tabName}`);
    });
}

function bindEvents() {
    document.querySelectorAll(".nav-tab").forEach((btn) => {
        btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    document.getElementById("btn-new-reservation").addEventListener("click", () => openCreateReservationModal());
    document.getElementById("btn-new-flight").addEventListener("click", () => openFlightModal());
    document.getElementById("btn-new-passenger").addEventListener("click", () => openPassengerModal());

    document.getElementById("flights-search").addEventListener("input", (e) => {
        state.flightsFilter = e.target.value;
        renderFlights();
    });

    document.getElementById("passengers-search").addEventListener("input", (e) => {
        state.passengersFilter = e.target.value;
        renderPassengers();
    });

    document.getElementById("reservation-lookup-form").addEventListener("submit", async (e) => {
        e.preventDefault();
        const code = document.getElementById("reservation-lookup-input").value.trim().toUpperCase();
        if (!code) return;
        try {
            const reservation = await api.getReservation(code);
            showLookupBanner(reservation);
        } catch (err) {
            document.getElementById("lookup-result").classList.add("hidden");
            showToast(err.message, "error");
        }
    });

    document.getElementById("reservations-tbody").addEventListener("click", async (e) => {
        const btn = e.target.closest("button[data-action]");
        if (!btn || btn.disabled) return;
        const code = btn.dataset.code;
        const reservation = state.reservations.find((r) => r.reservationNumber === code);
        if (!reservation) return;

        if (btn.dataset.action === "change-seat") {
            openChangeSeatModal(reservation);
        } else if (btn.dataset.action === "cancel-reservation") {
            if (!confirm(`Cancel reservation ${code} for ${reservation.passengerFirstName} ${reservation.passengerLastName}?`)) {
                return;
            }
            try {
                await api.cancelReservation(code);
                showToast(`Reservation ${code} cancelled. Cancellation email sent to Mailpit.`, "success");
                await refreshAll();
            } catch (err) {
                showToast(err.message, "error");
            }
        }
    });

    document.getElementById("flights-tbody").addEventListener("click", async (e) => {
        const btn = e.target.closest("button[data-action]");
        if (!btn || btn.disabled) return;
        const id = Number(btn.dataset.id);
        const flight = state.flights.find((f) => f.id === id);
        if (!flight) return;

        if (btn.dataset.action === "book-flight") {
            openCreateReservationModal(flight.id);
        } else if (btn.dataset.action === "edit-flight") {
            openFlightModal(flight);
        } else if (btn.dataset.action === "delete-flight") {
            if (!confirm(`Delete flight ${flight.flightNumber} (${flight.departureAirport} → ${flight.arrivalAirport})?`)) {
                return;
            }
            try {
                await api.deleteFlight(id);
                showToast(`Flight ${flight.flightNumber} deleted.`, "success");
                await refreshAll();
            } catch (err) {
                showToast(err.message, "error");
            }
        }
    });

    document.getElementById("passengers-tbody").addEventListener("click", async (e) => {
        const btn = e.target.closest("button[data-action]");
        if (!btn || btn.disabled) return;
        const id = Number(btn.dataset.id);
        const passenger = state.passengers.find((p) => p.id === id);
        if (!passenger) return;

        if (btn.dataset.action === "edit-passenger") {
            openPassengerModal(passenger);
        } else if (btn.dataset.action === "delete-passenger") {
            if (!confirm(`Delete passenger ${passenger.firstName} ${passenger.lastName}?`)) {
                return;
            }
            try {
                await api.deletePassenger(id);
                showToast("Passenger deleted.", "success");
                await refreshAll();
            } catch (err) {
                showToast(err.message, "error");
            }
        }
    });

    document.getElementById("modal-close").addEventListener("click", closeModal);
    document.getElementById("modal-backdrop").addEventListener("click", (e) => {
        if (e.target.id === "modal-backdrop" || e.target.hasAttribute("data-close-modal")) {
            closeModal();
        }
    });
    document.addEventListener("keydown", (e) => {
        if (e.key === "Escape") closeModal();
    });
}

bindEvents();
refreshAll();
