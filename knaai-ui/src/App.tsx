import { FormEvent, useCallback, useEffect, useMemo, useState } from "react";
import {
  api,
  AppointmentRequest,
  AuthSession,
  availableStarts,
  Booking,
  ChairAvailability,
  dateLabel,
  dateOnly,
  formatINR,
  jsonBody,
  localDateTime,
  Role,
  Salon,
  Service,
  timeLabel,
  User,
} from "./api";

const SESSION_KEY = "knaai-session";

function readSession(): AuthSession | null {
  try {
    const stored = sessionStorage.getItem(SESSION_KEY);
    return stored ? (JSON.parse(stored) as AuthSession) : null;
  } catch {
    sessionStorage.removeItem(SESSION_KEY);
    return null;
  }
}

function App() {
  const [session, setSession] = useState<AuthSession | null>(readSession);
  const [notice, setNotice] = useState("");

  const signIn = (next: AuthSession) => {
    sessionStorage.setItem(SESSION_KEY, JSON.stringify(next));
    setSession(next);
    setNotice("");
  };
  const signOut = () => {
    sessionStorage.removeItem(SESSION_KEY);
    setSession(null);
    setNotice("");
  };

  if (!session) {
    return <Login onLogin={signIn} />;
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand" href="#" aria-label="Knaai home">
          <span className="brand-mark">k</span>
          <span>knaai<span className="brand-dot">.</span></span>
        </a>
        <div className="topbar-right">
          <span className={`role-chip role-${session.role.toLowerCase()}`}>{session.role}</span>
          <button className="button button-quiet logout-button" onClick={signOut}>
            <svg aria-hidden="true" viewBox="0 0 24 24" fill="none">
              <path d="M10 4H5v16h5M14 8l4 4-4 4M8 12h10" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
            </svg>
            Log out
          </button>
        </div>
      </header>
      {notice && <div className="toast" role="status">{notice}</div>}
      {session.role === "USER" && (
        <UserDashboard session={session} notify={setNotice} />
      )}
      {session.role === "SALON" && (
        <SalonDashboard session={session} notify={setNotice} />
      )}
      {session.role === "ADMIN" && (
        <AdminDashboard session={session} notify={setNotice} />
      )}
    </div>
  );
}

type LoginProps = { onLogin: (session: AuthSession) => void };
type AccountForm = {
  name: string;
  phoneNumber: string;
  emailId: string;
  password: string;
  address: string;
  latitude: string;
  longitude: string;
  chairs: string;
};

function Login({ onLogin }: LoginProps) {
  const [role, setRole] = useState<Role>("USER");
  const [mode, setMode] = useState<"login" | "register">("login");
  const [emailId, setEmailId] = useState("");
  const [password, setPassword] = useState("");
  const [form, setForm] = useState<AccountForm>({
    name: "",
    phoneNumber: "",
    emailId: "",
    password: "",
    address: "",
    latitude: "",
    longitude: "",
    chairs: "1",
  });
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const submitLogin = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      const auth = await api<AuthSession>(`/auth/${role.toLowerCase()}/login`, {
        method: "POST",
        body: jsonBody({ emailId, password }),
      });
      onLogin(auth);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not log in");
    } finally {
      setBusy(false);
    }
  };

  const submitRegistration = async (event: FormEvent) => {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      if (role === "ADMIN") return;
      const body = role === "USER"
        ? {
            name: form.name,
            phoneNumber: form.phoneNumber,
            emailId: form.emailId,
            password: form.password,
          }
        : {
            name: form.name,
            phoneNumber: form.phoneNumber,
            emailId: form.emailId,
            password: form.password,
            address: form.address,
            latitude: Number(form.latitude),
            longitude: Number(form.longitude),
            chairs: Number(form.chairs),
          };
      await api(role === "USER" ? "/users" : "/salons", {
        method: "POST",
        body: jsonBody(body),
      });
      const auth = await api<AuthSession>(`/auth/${role.toLowerCase()}/login`, {
        method: "POST",
        body: jsonBody({ emailId: form.emailId, password: form.password }),
      });
      onLogin(auth);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not create account");
    } finally {
      setBusy(false);
    }
  };

  const setField = (field: keyof AccountForm, value: string) =>
    setForm((current) => ({ ...current, [field]: value }));

  const fillDemoCredentials = (demoRole: "USER" | "SALON") => {
    setRole(demoRole);
    setEmailId(demoRole === "USER" ? "user@knaai.test" : "salon@knaai.test");
    setPassword("password");
    setError("");
  };

  return (
    <main className="login-layout">
      <section className="login-intro">
        <div className="brand brand-light"><span className="brand-mark">k</span><span>knaai<span className="brand-dot">.</span></span></div>
        <div className="intro-copy">
          <p className="eyebrow">GOOD HAIR, GOOD DAY</p>
          <h1>Your next<br />great hair day<br /><em>starts here.</em></h1>
          <p>Find your people. Pick your time. Show up feeling like you.</p>
        </div>
        <div className="intro-foot"><span>01</span><span>Thoughtful bookings for your best self.</span></div>
        <div className="intro-orb orb-one" /><div className="intro-orb orb-two" />
      </section>
      <section className="login-panel">
        <div className="login-box">
          <p className="eyebrow muted-eyebrow">WELCOME TO KNAAI</p>
          <h2>{mode === "register" ? "Create your account" : "Good to see you."}</h2>
          <p className="subheading">Choose how you’d like to continue.</p>
          <div className="role-tabs" role="tablist" aria-label="Account type">
            {(["USER", "SALON", "ADMIN"] as Role[]).map((nextRole) => (
              <button
                key={nextRole}
                className={role === nextRole ? "role-tab selected" : "role-tab"}
                onClick={() => {
                  setRole(nextRole);
                  if (nextRole === "ADMIN") setMode("login");
                  setError("");
                }}
                role="tab"
                aria-selected={role === nextRole}
              >
                {nextRole === "USER" ? "Guest" : nextRole === "SALON" ? "Salon" : "Admin"}
              </button>
            ))}
          </div>
          {role !== "ADMIN" && (
            <div className="mode-toggle">
              <button className={mode === "login" ? "mode-active" : ""} onClick={() => setMode("login")}>Log in</button>
              <button className={mode === "register" ? "mode-active" : ""} onClick={() => setMode("register")}>Create account</button>
            </div>
          )}
          {error && <div className="form-error" role="alert">{error}</div>}
          {mode === "login" ? (
            <>
              {role !== "ADMIN" && <div className="demo-credentials">
                <span>Try a demo account</span>
                <button type="button" onClick={() => fillDemoCredentials("USER")}>User</button>
                <button type="button" onClick={() => fillDemoCredentials("SALON")}>Salon</button>
                <small>Both demo accounts use password: password</small>
              </div>}
              <form className="form-stack" onSubmit={submitLogin}>
                <label>Email address<input type="email" autoComplete="email" required value={emailId} onChange={(event) => setEmailId(event.target.value)} placeholder="you@example.com" /></label>
                <label>Password<input type="password" autoComplete="current-password" required value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Your password" /></label>
                {role === "ADMIN" && <p className="hint">Admin access is configured by the backend operator.</p>}
                <button className="button button-primary full-button" disabled={busy}>{busy ? "One moment…" : "Continue"} <span aria-hidden="true">→</span></button>
              </form>
            </>
          ) : (
            <form className="form-stack" onSubmit={submitRegistration}>
              <label>{role === "SALON" ? "Salon name" : "Your name"}<input required value={form.name} onChange={(event) => setField("name", event.target.value)} placeholder={role === "SALON" ? "Studio name" : "Full name"} /></label>
              <label>Phone number<input required inputMode="numeric" value={form.phoneNumber} onChange={(event) => setField("phoneNumber", event.target.value)} placeholder="10–15 digits" /></label>
              <label>Email address<input type="email" required value={form.emailId} onChange={(event) => setField("emailId", event.target.value)} placeholder="you@example.com" /></label>
              <label>Password<input type="password" minLength={8} required value={form.password} onChange={(event) => setField("password", event.target.value)} placeholder="At least 8 characters" /></label>
              {role === "SALON" && (
                <>
                  <label>Address<input required value={form.address} onChange={(event) => setField("address", event.target.value)} placeholder="Street, city" /></label>
                  <div className="input-row">
                    <label>Latitude<input required type="number" step="any" value={form.latitude} onChange={(event) => setField("latitude", event.target.value)} placeholder="37.77" /></label>
                    <label>Longitude<input required type="number" step="any" value={form.longitude} onChange={(event) => setField("longitude", event.target.value)} placeholder="-122.42" /></label>
                  </div>
                  <label>Chairs<input type="number" min="1" required value={form.chairs} onChange={(event) => setField("chairs", event.target.value)} /></label>
                </>
              )}
              <button className="button button-primary full-button" disabled={busy}>{busy ? "Creating…" : "Create account"} <span aria-hidden="true">→</span></button>
            </form>
          )}
          <p className="login-legal">By continuing, you agree to a little more time for yourself.</p>
        </div>
      </section>
    </main>
  );
}

function useAction(notify: (message: string) => void) {
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const run = async (action: () => Promise<void>, success?: string) => {
    setBusy(true);
    setError("");
    try {
      await action();
      if (success) notify(success);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Something went wrong");
    } finally {
      setBusy(false);
    }
  };
  return { error, busy, run };
}

function PageHeading({ eyebrow, title, copy, children }: { eyebrow: string; title: string; copy: string; children?: React.ReactNode }) {
  return (
    <div className="page-heading">
      <div><p className="eyebrow muted-eyebrow">{eyebrow}</p><h1>{title}</h1><p className="subheading">{copy}</p></div>
      {children}
    </div>
  );
}

function UserDashboard({ session, notify }: { session: AuthSession; notify: (message: string) => void }) {
  const [profile, setProfile] = useState<User | null>(null);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [salons, setSalons] = useState<Salon[]>([]);
  const [selectedSalon, setSelectedSalon] = useState<Salon | null>(null);
  const [availability, setAvailability] = useState<ChairAvailability[]>([]);
  const [salonServices, setSalonServices] = useState<Service[]>([]);
  const [selectedServiceIds, setSelectedServiceIds] = useState<string[]>([]);
  const [selectedChair, setSelectedChair] = useState("");
  const [selectedStart, setSelectedStart] = useState("");
  const date = dateOnly(new Date());
  const [latitude, setLatitude] = useState("12.9393122");
  const [longitude, setLongitude] = useState("77.6772831");
  const [rangeKm, setRangeKm] = useState("5");
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState("");
  const action = useAction(notify);

  const reloadBookings = useCallback(async () => {
    const next = await api<Booking[]>(`/users/${session.accountId}/bookings`, {}, session.token);
    setBookings(next);
  }, [session]);

  useEffect(() => {
    void Promise.all([
      api<User>(`/users/${session.accountId}`, {}, session.token).then(setProfile),
      reloadBookings(),
    ]).catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load your profile"));
  }, [session, reloadBookings]);

  const searchSalons = async (event: FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError("");
    try {
      const query = new URLSearchParams({ latitude, longitude, rangeKm });
      setSalons(await api<Salon[]>(`/salons?${query}`, {}, session.token));
      setSelectedSalon(null);
      setAvailability([]);
      setSalonServices([]);
      setSelectedServiceIds([]);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not find salons");
    } finally {
      setLoading(false);
    }
  };

  const locateMe = () => {
    if (!navigator.geolocation) {
      setError("Location is unavailable in this browser. Enter coordinates instead.");
      return;
    }
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        setLatitude(coords.latitude.toFixed(5));
        setLongitude(coords.longitude.toFixed(5));
      },
      () => setError("Location permission was not granted. Enter coordinates instead."),
    );
  };

  const openSalon = async (salon: Salon) => {
    setSelectedSalon(salon);
    setSelectedServiceIds([]);
    setSelectedChair("");
    setSelectedStart("");
    setError("");
    try {
      const [next, menu] = await Promise.all([
        api<ChairAvailability[]>(`/salons/${salon.id}/availability?date=${date}`, {}, session.token),
        api<Service[]>(`/salons/${salon.id}/services`, {}, session.token),
      ]);
      setAvailability(next);
      setSalonServices(menu);
    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "Could not load salon slots");
    }
  };

  const bookSelected = async () => {
    if (!selectedSalon || !selectedServiceIds.length || !selectedChair || !selectedStart) return;
    if (activeCount > 0) {
      setError("You already have an active booking. Update or cancel it before booking another.");
      return;
    }
    await action.run(async () => {
      const request: AppointmentRequest = {
        salonId: selectedSalon.id,
        chairNumber: Number(selectedChair),
        startTime: selectedStart,
        serviceIds: selectedServiceIds,
      };
      await api("/bookings", { method: "POST", body: jsonBody(request) }, session.token);
      setSelectedServiceIds([]);
      setSelectedChair("");
      setSelectedStart("");
      await Promise.all([reloadBookings(), openSalon(selectedSalon)]);
    }, "Your booking is confirmed");
  };

  const updateBooking = async (booking: Booking, request: AppointmentRequest) => {
    await action.run(async () => {
      await api(`/bookings/${booking.id}`, { method: "PUT", body: jsonBody(request) }, session.token);
      await reloadBookings();
      if (selectedSalon?.id === booking.salon.id) await openSalon(selectedSalon);
    }, "Booking updated");
  };

  const cancelBooking = async (booking: Booking) => {
    await action.run(async () => {
      await api(`/bookings/${booking.id}/cancel`, { method: "POST" }, session.token);
      await reloadBookings();
      if (selectedSalon?.id === booking.salon.id) await openSalon(selectedSalon);
    }, "Booking cancelled");
  };

  const deleteBooking = async (booking: Booking) => {
    if (!window.confirm("Permanently delete this booking?")) return;
    await action.run(async () => {
      await api(`/bookings/${booking.id}`, { method: "DELETE" }, session.token);
      await reloadBookings();
    }, "Booking deleted");
  };

  const activeCount = bookings.filter((booking) => booking.status === "ACTIVE").length;
  return (
    <main className="dashboard">
      <PageHeading eyebrow="YOUR LITTLE ESCAPE" title={`Hey${profile?.name ? `, ${profile.name.split(" ")[0]}` : ""}.`} copy="A little time for you looks good on the calendar." />
      {(error || action.error) && <div className="form-error" role="alert">{error || action.error}</div>}
      <div className="stat-strip">
        <div className="stat-card"><span>Upcoming</span><strong>{activeCount.toString().padStart(2, "0")}</strong><small>active booking{activeCount === 1 ? "" : "s"}</small></div>
        <div className="stat-card"><span>Profile</span><strong>{profile?.name?.slice(0, 1).toUpperCase() ?? "—"}</strong><small>{profile?.emailId ?? "Loading account…"}</small></div>
        <div className="stat-card stat-note"><span>Make room for yourself</span><strong>Good things<br />are on the way.</strong></div>
      </div>

      <section className="section-block">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">FIND YOUR NEXT APPOINTMENT</p><h2>Salons around you</h2></div><button className="text-button" onClick={locateMe}>◎ Use my location</button></div>
        <form className="search-bar" onSubmit={searchSalons}>
          <label>Latitude<input required type="number" step="any" value={latitude} onChange={(event) => setLatitude(event.target.value)} placeholder="37.7749" /></label>
          <label>Longitude<input required type="number" step="any" value={longitude} onChange={(event) => setLongitude(event.target.value)} placeholder="-122.4194" /></label>
          <label>Within km<input required type="number" min="0.1" step="any" value={rangeKm} onChange={(event) => setRangeKm(event.target.value)} /></label>
          <button className="button button-dark" disabled={loading}>{loading ? "Searching…" : "Find salons"} <span>→</span></button>
        </form>
        <div className="salon-grid">
          {salons.map((salon) => <button key={salon.id} className="salon-card" onClick={() => void openSalon(salon)}>
            <span className="salon-avatar">{salon.name.slice(0, 1).toUpperCase()}</span>
            <span className="salon-card-copy"><strong>{salon.name}</strong><span>{salon.address}</span><small>{salon.chairs} chair{salon.chairs === 1 ? "" : "s"} · {salon.latitude}, {salon.longitude}</small></span>
            <span className="card-arrow">↗</span>
          </button>)}
          {!salons.length && <div className="empty-card">Enter your coordinates to discover nearby salons.</div>}
        </div>
      </section>

      {selectedSalon && <section className="section-block detail-panel">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">MAKE IT YOURS</p><h2>{selectedSalon.name}</h2><p className="subheading">{selectedSalon.address}</p></div><button className="icon-button" aria-label="Close salon details" onClick={() => setSelectedSalon(null)}>×</button></div>
        <div className="date-row"><strong>Appointments are available for today only</strong><span>{availability.length} chair{availability.length === 1 ? "" : "s"} configured</span></div>
        <div className="service-list">
          {availability.map((chair) => <div key={chair.chairNumber}>
            <span>Chair {chair.chairNumber} · {timeLabel(chair.workingHourStart)}–{timeLabel(chair.workingHourEnd)}</span>
            <strong>{chair.bookings.length ? `${chair.bookings.length} booked` : "Open"}</strong>
            {chair.bookings.length > 0 && <small>{chair.bookings.map((booking) => `${timeLabel(booking.startTime)}–${timeLabel(booking.endTime)}`).join(", ")}</small>}
          </div>)}
          {!availability.length && <small>No chairs have working hours set for today.</small>}
        </div>
        <div className="service-list">
          {salonServices.map((service) => <label key={service.id} className="service-choice">
            <input type="checkbox" checked={selectedServiceIds.includes(service.id)} onChange={(event) => {
              setSelectedServiceIds((current) => event.target.checked
                ? [...current, service.id] : current.filter((id) => id !== service.id));
              setSelectedStart("");
            }} />
            <span>{service.name} · {formatINR(Number(service.price))} · {service.durationMinutes} min</span>
          </label>)}
          {!salonServices.length && <div className="empty-card">This salon has not listed any services.</div>}
        </div>
        <div className="search-bar appointment-picker">
          <label>Chair<select value={selectedChair} onChange={(event) => { setSelectedChair(event.target.value); setSelectedStart(""); }}>
            <option value="">Choose a chair…</option>
            {availability.map((chair) => <option key={chair.chairNumber} value={chair.chairNumber}>Chair {chair.chairNumber} · {timeLabel(chair.workingHourStart)}–{timeLabel(chair.workingHourEnd)}</option>)}
          </select></label>
          <label>Start time<select value={selectedStart} onChange={(event) => setSelectedStart(event.target.value)} disabled={!selectedChair || !selectedServiceIds.length}>
            <option value="">Choose a time…</option>
            {availability.find((chair) => chair.chairNumber === Number(selectedChair)) &&
              availableStarts(availability.find((chair) => chair.chairNumber === Number(selectedChair))!,
                salonServices.filter((service) => selectedServiceIds.includes(service.id))
                  .reduce((sum, service) => sum + service.durationMinutes, 0))
                .map((start) => <option key={start} value={start}>{timeLabel(start)}</option>)}
          </select></label>
          <div className="selection-summary">Total: {formatINR(salonServices.filter((service) => selectedServiceIds.includes(service.id)).reduce((sum, service) => sum + Number(service.price), 0))} · {salonServices.filter((service) => selectedServiceIds.includes(service.id)).reduce((sum, service) => sum + service.durationMinutes, 0)} min</div>
        </div>
        <div className="booking-action"><span>{activeCount > 0 ? "Cancel your active appointment before booking another." : "Select one or more services, a chair, and a time today."}</span><button className="button button-primary" disabled={!selectedStart || activeCount > 0 || action.busy} onClick={() => void bookSelected()}>{action.busy ? "Booking…" : "Book appointment"} <span>→</span></button></div>
      </section>}

      <section className="section-block">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">YOUR APPOINTMENTS</p><h2>Booking history</h2></div><span className="result-count">{bookings.length} total</span></div>
        <div className="booking-list">
          {bookings.map((booking) => <UserBooking key={booking.id} booking={booking} token={session.token} onCancel={() => void cancelBooking(booking)} onDelete={() => void deleteBooking(booking)} onUpdate={(request) => void updateBooking(booking, request)} busy={action.busy} />)}
          {!bookings.length && <div className="empty-card">Your bookings will find a home here.</div>}
        </div>
      </section>
      <ProfileCard profile={profile} />
    </main>
  );
}

function UserBooking({ booking, token, onCancel, onDelete, onUpdate, busy }: {
  booking: Booking; token: string; onCancel: () => void; onDelete: () => void;
  onUpdate: (request: AppointmentRequest) => void; busy: boolean;
}) {
  const [chairs, setChairs] = useState<ChairAvailability[]>([]);
  const [selected, setSelected] = useState("");
  const day = dateOnly(new Date(booking.slot.startTime));
  const services = booking.slot.services;
  useEffect(() => {
    void api<ChairAvailability[]>(`/salons/${booking.salon.id}/availability?date=${day}`, {}, token)
      .then(setChairs)
      .catch(() => setChairs([]));
  }, [booking.salon.id, day, token]);
  const alternatives = chairs.flatMap((chair) => availableStarts(chair, booking.slot.durationMinutes)
    .map((startTime) => ({ chair, startTime })));
  const reschedule = () => {
    const [chairNumber, startTime] = selected.split("|");
    if (!chairNumber || !startTime) return;
    onUpdate({ salonId: booking.salon.id, chairNumber: Number(chairNumber), startTime, serviceIds: services.map((service) => service.id) });
  };
  return (
    <article className="booking-row">
      <div className="booking-date"><strong>{dateLabel(booking.slot.startTime)}</strong><span>{timeLabel(booking.slot.startTime)}</span></div>
      <div className="booking-info"><strong>{booking.salon.name}</strong><span>{services.map((service) => service.name).join(", ")} · {formatINR(Number(booking.slot.totalPrice))}</span><small>{booking.salon.address} · Chair {booking.slot.chairNumber}</small></div>
      <span className={`status-pill status-${booking.status.toLowerCase()}`}>{booking.status}</span>
      {booking.status === "ACTIVE" && <div className="row-actions">
        <select aria-label="Change booking time" value={selected} onChange={(event) => setSelected(event.target.value)}>
          <option value="">Change time…</option>
          {alternatives.filter(({ startTime }) => startTime !== booking.slot.startTime).map(({ chair, startTime }) =>
            <option key={`${chair.chairNumber}|${startTime}`} value={`${chair.chairNumber}|${startTime}`}>Chair {chair.chairNumber} · {timeLabel(startTime)}</option>)}
        </select>
        <button className="text-button" disabled={!selected || busy} onClick={reschedule}>Update</button>
        <button className="text-button danger-text" disabled={busy} onClick={onCancel}>Cancel</button>
      </div>}
      <button className="icon-button delete-icon" aria-label="Delete booking" disabled={busy} onClick={onDelete}>×</button>
    </article>
  );
}

function ProfileCard({ profile }: { profile: User | null }) {
  return <section className="profile-card"><div className="profile-avatar">{profile?.name?.slice(0, 1).toUpperCase() ?? "?"}</div><div><p className="eyebrow muted-eyebrow">YOUR PROFILE</p><h3>{profile?.name ?? "Loading profile…"}</h3><span>{profile?.emailId}</span></div><div className="profile-meta"><span>{profile?.phoneNumber}</span><small>Member account</small></div></section>;
}

function SalonDashboard({ session, notify }: { session: AuthSession; notify: (message: string) => void }) {
  const [salonPage, setSalonPage] = useState<"studio" | "dashboard" | "previous-bookings">("studio");
  const [salon, setSalon] = useState<Salon | null>(null);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [chairAvailability, setChairAvailability] = useState<ChairAvailability[]>([]);
  const [services, setServices] = useState<Service[]>([]);
  const [serviceName, setServiceName] = useState("");
  const [servicePrice, setServicePrice] = useState("");
  const [serviceDuration, setServiceDuration] = useState("30");
  const [editingServiceId, setEditingServiceId] = useState<string | null>(null);
  const [hours, setHours] = useState<{ chairNumber: number; start: string; end: string }[]>([]);
  const [bookingChair, setBookingChair] = useState("");
  const [bookingStart, setBookingStart] = useState("");
  const [bookingServiceIds, setBookingServiceIds] = useState<string[]>([]);
  const [walkInName, setWalkInName] = useState("");
  const [walkInPhone, setWalkInPhone] = useState("");
  const [error, setError] = useState("");
  const action = useAction(notify);
  const today = dateOnly(new Date());

  const refresh = useCallback(async () => {
    const [salonInfo, nextBookings, nextServices, nextAvailability] = await Promise.all([
      api<Salon>(`/salons/${session.accountId}`, {}, session.token),
      api<Booking[]>(`/bookings/salons/${session.accountId}`, {}, session.token),
      api<Service[]>(`/salons/${session.accountId}/services`, {}, session.token),
      api<ChairAvailability[]>(`/salons/${session.accountId}/availability?date=${today}`, {}, session.token),
    ]);
    setSalon(salonInfo);
    setBookings(nextBookings);
    setServices(nextServices);
    setChairAvailability(nextAvailability);
    setHours(Array.from({ length: salonInfo.chairs }, (_, index) => {
      const chairNumber = index + 1;
      const existing = nextAvailability.find((chair) => chair.chairNumber === chairNumber);
      return {
        chairNumber,
        start: existing ? new Date(existing.workingHourStart).toTimeString().slice(0, 5) : "09:00",
        end: existing ? new Date(existing.workingHourEnd).toTimeString().slice(0, 5) : "17:00",
      };
    }));
  }, [session, today]);

  useEffect(() => {
    void refresh().catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load salon"));
  }, [refresh]);

  const addService = async (event: FormEvent) => {
    event.preventDefault();
    if (!salon) return;
    await action.run(async () => {
      const service = await api<Service>(
        editingServiceId
          ? `/salons/${salon.id}/services/${editingServiceId}`
          : `/salons/${salon.id}/services`,
        {
        method: editingServiceId ? "PUT" : "POST",
        body: jsonBody({ name: serviceName, price: Number(servicePrice), durationMinutes: Number(serviceDuration) }),
        },
        session.token,
      );
      setServices((current) => [...current.filter((item) => item.id !== service.id), service]);
      setEditingServiceId(null);
      setServiceName("");
      setServicePrice("");
      setServiceDuration("30");
    }, editingServiceId ? "Service updated" : "Service added");
  };

  const editService = (service: Service) => {
    setEditingServiceId(service.id);
    setServiceName(service.name);
    setServicePrice(String(service.price));
    setServiceDuration(String(service.durationMinutes));
  };

  const cancelServiceEdit = () => {
    setEditingServiceId(null);
    setServiceName("");
    setServicePrice("");
    setServiceDuration("30");
  };

  const saveAvailability = async (event: FormEvent) => {
    event.preventDefault();
    if (!salon) return;
    await action.run(async () => {
      const next = await api<ChairAvailability[]>(`/salons/${salon.id}/availability`, {
        method: "PUT",
        body: jsonBody({
          date: today,
          chairs: hours.map((chair) => ({
            chairNumber: chair.chairNumber,
            workingHourStart: localDateTime(today, chair.start),
            workingHourEnd: localDateTime(today, chair.end),
          })),
        }),
      }, session.token);
      setChairAvailability(next);
    }, "Today's chair hours saved");
  };

  const changeChairCount = async (nextCount: number) => {
    if (!salon || nextCount < 1) return;
    await action.run(async () => {
      const updatedSalon = await api<Salon>(`/salons/${salon.id}/chairs`, {
        method: "PUT",
        body: jsonBody({ chairs: nextCount }),
      }, session.token);
      setSalon(updatedSalon);
      setHours((current) => nextCount > salon.chairs
        ? [...current, { chairNumber: nextCount, start: "09:00", end: "17:00" }]
        : current.filter((chair) => chair.chairNumber <= nextCount));
      if (nextCount < salon.chairs) {
        setChairAvailability((current) => current.filter((chair) => chair.chairNumber <= nextCount));
      }
    }, nextCount > salon.chairs ? "Chair added" : "Chair removed");
  };

  const addBooking = async (event: FormEvent) => {
    event.preventDefault();
    if (!salon) return;
    await action.run(async () => {
      await api(`/bookings/salons/${salon.id}`, {
        method: "POST",
        body: jsonBody({
          salonId: salon.id,
          chairNumber: Number(bookingChair),
          startTime: bookingStart,
          serviceIds: bookingServiceIds,
          customerName: walkInName,
          customerPhone: walkInPhone.trim() || null,
        }),
      }, session.token);
      setWalkInName("");
      setWalkInPhone("");
      setBookingStart("");
      setBookingServiceIds([]);
      await refresh();
    }, "Booking added to the queue");
  };

  const completeBooking = async (booking: Booking) => action.run(async () => {
    await api(`/bookings/salons/${session.accountId}/${booking.id}/complete`, { method: "POST" }, session.token);
    await refresh();
  }, "Service completed");

  const removeBooking = async (booking: Booking) => {
    if (!window.confirm("Delete this booking from the queue?")) return;
    await action.run(async () => {
      await api(`/bookings/salons/${session.accountId}/${booking.id}`, { method: "DELETE" }, session.token);
      await refresh();
    }, "Booking removed");
  };

  const moveBooking = async (bookingId: string, request: AppointmentRequest) => action.run(async () => {
    await api(`/bookings/salons/${session.accountId}/${bookingId}`, {
      method: "PUT",
      body: jsonBody(request),
    }, session.token);
    await refresh();
  }, "Booking updated");

  const active = bookings.filter((booking) => booking.status === "ACTIVE");
  const past = bookings.filter((booking) => booking.status !== "ACTIVE");
  const bookingDuration = services.filter((service) => bookingServiceIds.includes(service.id))
    .reduce((sum, service) => sum + service.durationMinutes, 0);
  const bookingPrice = services.filter((service) => bookingServiceIds.includes(service.id))
    .reduce((sum, service) => sum + Number(service.price), 0);
  const selectedBookingChair = chairAvailability.find((chair) => chair.chairNumber === Number(bookingChair));
  const bookingTimes = selectedBookingChair ? availableStarts(selectedBookingChair, bookingDuration) : [];
  const dailyEarnings = Array.from(bookings.reduce((totals, booking) => {
    if (booking.status !== "COMPLETED") return totals;
    const date = booking.slot.startTime.slice(0, 10);
    const entry = totals.get(date) ?? { cents: 0, count: 0 };
    entry.cents += Math.round(Number(booking.slot.totalPrice) * 100);
    entry.count += 1;
    totals.set(date, entry);
    return totals;
  }, new Map<string, { cents: number; count: number }>()).entries())
    .sort(([dateA], [dateB]) => dateB.localeCompare(dateA));
  return (
    <main className="dashboard">
      <PageHeading eyebrow="SALON STUDIO" title={salon?.name ?? "Your studio"} copy={salon ? `${salon.address} · ${salon.chairs} chair${salon.chairs === 1 ? "" : "s"}` : "Loading salon profile…"} />
      {(error || action.error) && <div className="form-error" role="alert">{error || action.error}</div>}
      <nav className="salon-tabs" aria-label="Salon pages" role="tablist">
        <button role="tab" aria-selected={salonPage === "studio"} className={salonPage === "studio" ? "salon-tab selected" : "salon-tab"} onClick={() => setSalonPage("studio")}>Studio</button>
        <button role="tab" aria-selected={salonPage === "dashboard"} className={salonPage === "dashboard" ? "salon-tab selected" : "salon-tab"} onClick={() => setSalonPage("dashboard")}>Dashboard</button>
        <button role="tab" aria-selected={salonPage === "previous-bookings"} className={salonPage === "previous-bookings" ? "salon-tab selected" : "salon-tab"} onClick={() => setSalonPage("previous-bookings")}>Previous bookings</button>
      </nav>
      {salonPage === "dashboard" && <section className="section-block">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">COMPLETED SERVICES</p><h2>Date-wise earnings</h2></div></div>
        <div className="earnings-list">
          {dailyEarnings.map(([date, earnings]) => <div className="earnings-row" key={date}>
            <strong>{dateLabel(`${date}T00:00:00`)}</strong>
            <span>{earnings.count} completed booking{earnings.count === 1 ? "" : "s"}</span>
            <strong>{formatINR(earnings.cents / 100)}</strong>
          </div>)}
          {!dailyEarnings.length && <div className="empty-card">Earnings from completed bookings will appear here.</div>}
        </div>
      </section>}
      {salonPage === "studio" && <>
      <div className="stat-strip">
        <div className="stat-card"><span>In the queue</span><strong>{active.length.toString().padStart(2, "0")}</strong><small>active appointments</small></div>
        <div className="stat-card"><span>Chairs configured</span><strong>{chairAvailability.length.toString().padStart(2, "0")}</strong><small>for today</small></div>
        <div className="stat-card stat-note"><span>Studio coordinates</span><strong>{salon ? `${salon.latitude}, ${salon.longitude}` : "—"}</strong><small>{salon?.emailId}</small></div>
      </div>

      <section className="section-block">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">TODAY</p><h2>Your booking queue</h2></div><span className="result-count">{active.length} active</span></div>
        <div className="booking-list">
          {active.map((booking) => <SalonBooking key={booking.id} booking={booking} chairs={chairAvailability} busy={action.busy} onComplete={() => void completeBooking(booking)} onDelete={() => void removeBooking(booking)} onMove={(request) => void moveBooking(booking.id, request)} />)}
          {!active.length && <div className="empty-card">No active appointments. Your queue is all yours.</div>}
        </div>
      </section>

      <section className="section-block form-card schedule-card">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">TODAY'S HOURS</p><h2>Set chair availability</h2></div>
          <div className="chair-controls">
            <button type="button" className="button button-quiet chair-count-button" disabled={!salon || salon.chairs <= 1 || action.busy} onClick={() => void changeChairCount((salon?.chairs ?? 1) - 1)}>− Remove chair</button>
            <button type="button" className="button button-dark chair-count-button" disabled={!salon || action.busy} onClick={() => void changeChairCount((salon?.chairs ?? 0) + 1)}>+ Add chair</button>
          </div>
        </div>
        <form className="form-stack" onSubmit={saveAvailability}>
          {hours.map((chair, index) => <div className="chair-hours-row" key={chair.chairNumber}>
            <strong className="chair-row-label">Chair {chair.chairNumber}</strong>
            <label>Opens<input required type="time" value={chair.start} onChange={(event) => setHours((current) => current.map((entry, itemIndex) => itemIndex === index ? { ...entry, start: event.target.value } : entry))} /></label>
            <label>Closes<input required type="time" value={chair.end} onChange={(event) => setHours((current) => current.map((entry, itemIndex) => itemIndex === index ? { ...entry, end: event.target.value } : entry))} /></label>
          </div>)}
          <button className="button button-dark" disabled={!salon || action.busy}>Save today's availability <span>→</span></button>
        </form>
        <p className="hint">After adding a chair, save today's availability to make its hours available for bookings. A chair with an active booking cannot be removed.</p>
        <div className="service-list">{chairAvailability.map((chair) => <div key={chair.chairNumber}><span>Chair {chair.chairNumber} · {timeLabel(chair.workingHourStart)}–{timeLabel(chair.workingHourEnd)}</span><strong>{chair.bookings.length} booked</strong></div>)}</div>
      </section>

      <div className="management-grid">
        <section className="section-block form-card">
          <div className="section-title"><div><p className="eyebrow muted-eyebrow">WALK-INS & CALLS</p><h2>Add a booking</h2></div></div>
          <form className="form-stack" onSubmit={addBooking}>
            <label>Customer name<input required value={walkInName} onChange={(event) => setWalkInName(event.target.value)} /></label>
            <label>Customer phone (optional)<input type="tel" value={walkInPhone} onChange={(event) => setWalkInPhone(event.target.value)} /></label>
            <label>Chair<select required value={bookingChair} onChange={(event) => { setBookingChair(event.target.value); setBookingStart(""); }}><option value="">Choose a chair…</option>{chairAvailability.map((chair) => <option key={chair.chairNumber} value={chair.chairNumber}>Chair {chair.chairNumber}</option>)}</select></label>
            <div className="service-list">
              {services.map((service) => <label key={service.id} className="service-choice"><input type="checkbox" checked={bookingServiceIds.includes(service.id)} onChange={(event) => {
                setBookingServiceIds((current) => event.target.checked ? [...current, service.id] : current.filter((id) => id !== service.id));
                setBookingStart("");
              }} /><span>{service.name} · {formatINR(Number(service.price))} · {service.durationMinutes} min</span></label>)}
            </div>
            <label>Start time<select required value={bookingStart} onChange={(event) => setBookingStart(event.target.value)} disabled={!bookingDuration}><option value="">Choose a time…</option>{bookingTimes.map((start) => <option key={start} value={start}>{timeLabel(start)}</option>)}</select></label>
            <small>Total {formatINR(bookingPrice)} · {bookingDuration} min</small>
            <button className="button button-dark" disabled={!salon || !bookingStart || action.busy}>Add walk-in <span>→</span></button>
          </form>
          <p className="hint">Walk-ins are booked against a chair's available hours and are not linked to a Knaai user account.</p>
        </section>
        <section className="section-block form-card">
          <div className="section-title"><div><p className="eyebrow muted-eyebrow">YOUR MENU</p><h2>{editingServiceId ? "Update service" : "Offer a service"}</h2></div></div>
          <form className="form-stack" onSubmit={addService}>
            <label>Service name<input required value={serviceName} onChange={(event) => setServiceName(event.target.value)} placeholder="Signature cut" /></label>
            <label>Price (INR)<input required type="number" min="0.01" step="0.01" value={servicePrice} onChange={(event) => setServicePrice(event.target.value)} placeholder="1200.00" /></label>
            <label>Duration (minutes)<input required type="number" min="1" max="1440" step="1" value={serviceDuration} onChange={(event) => setServiceDuration(event.target.value)} /></label>
            <div className="service-form-actions">
              <button className="button button-dark" disabled={!salon || action.busy}>{editingServiceId ? "Save changes" : "Add service"} <span>→</span></button>
              {editingServiceId && <button type="button" className="text-button" disabled={action.busy} onClick={cancelServiceEdit}>Cancel</button>}
            </div>
          </form>
          <div className="service-list">{services.map((service) => <div key={service.id}><span>{service.name} · {service.durationMinutes} min</span><strong>{formatINR(Number(service.price))}</strong><button type="button" className="text-button" disabled={action.busy} onClick={() => editService(service)}>Edit</button></div>)}{!services.length && <small>Add services to offer appointments.</small>}</div>
        </section>
      </div>
      </>}
      {salonPage === "previous-bookings" && <section className="section-block">
        <div className="section-title"><div><p className="eyebrow muted-eyebrow">THE ARCHIVE</p><h2>Previous bookings</h2></div></div>
        <div className="booking-list">{past.map((booking) => <article key={booking.id} className="booking-row"><div className="booking-date"><strong>{dateLabel(booking.slot.startTime)}</strong><span>{timeLabel(booking.slot.startTime)}</span></div><div className="booking-info"><strong>{booking.user?.name ?? booking.customerName ?? "Customer"}</strong><span>{booking.slot.services.map((service) => service.name).join(", ")} · {formatINR(Number(booking.slot.totalPrice))}</span><small>{booking.user?.phoneNumber ?? booking.customerPhone}</small></div><span className={`status-pill status-${booking.status.toLowerCase()}`}>{booking.status}</span></article>)}{!past.length && <div className="empty-card">Completed appointments will appear here.</div>}</div>
      </section>}
    </main>
  );
}

function SalonBooking({ booking, chairs, busy, onComplete, onDelete, onMove }: {
  booking: Booking; chairs: ChairAvailability[]; busy: boolean; onComplete: () => void;
  onDelete: () => void; onMove: (request: AppointmentRequest) => void;
}) {
  const [selected, setSelected] = useState("");
  const alternatives = chairs.flatMap((chair) => availableStarts(chair, booking.slot.durationMinutes)
    .map((startTime) => ({ chair, startTime })));
  const move = () => {
    const [chairNumber, startTime] = selected.split("|");
    if (!chairNumber || !startTime) return;
    onMove({ salonId: booking.salon.id, chairNumber: Number(chairNumber), startTime, serviceIds: booking.slot.services.map((service) => service.id) });
  };
  const name = booking.user?.name ?? booking.customerName ?? "Customer";
  const phone = booking.user?.phoneNumber ?? booking.customerPhone ?? "Customer details";
  return (
    <article className="booking-row">
      <div className="booking-date"><strong>{dateLabel(booking.slot.startTime)}</strong><span>{timeLabel(booking.slot.startTime)}</span></div>
      <div className="booking-info"><strong>{name}</strong><span>{booking.slot.services.map((service) => service.name).join(", ")} · {formatINR(Number(booking.slot.totalPrice))}</span><small>{phone} · Chair {booking.slot.chairNumber}</small></div>
      <span className="status-pill status-active">ACTIVE</span>
      <div className="row-actions">
        <select aria-label="Move customer booking" value={selected} onChange={(event) => setSelected(event.target.value)}><option value="">Move time…</option>{alternatives.filter(({ chair, startTime }) => chair.chairNumber !== booking.slot.chairNumber || startTime !== booking.slot.startTime).map(({ chair, startTime }) => <option key={`${chair.chairNumber}|${startTime}`} value={`${chair.chairNumber}|${startTime}`}>Chair {chair.chairNumber} · {timeLabel(startTime)}</option>)}</select>
        <button className="text-button" disabled={!selected || busy} onClick={move}>Update</button>
        <button className="text-button" disabled={busy} onClick={onComplete}>Fulfil</button>
        <button className="text-button danger-text" disabled={busy} onClick={onDelete}>Delete</button>
      </div>
    </article>
  );
}

function AdminDashboard({ session, notify }: { session: AuthSession; notify: (message: string) => void }) {
  const [users, setUsers] = useState<User[]>([]);
  const [salons, setSalons] = useState<Salon[]>([]);
  const [bookings, setBookings] = useState<Booking[]>([]);
  const [section, setSection] = useState<"bookings" | "users" | "salons">("bookings");
  const [error, setError] = useState("");
  const action = useAction(notify);

  const refresh = useCallback(async () => {
    const [nextUsers, nextSalons, nextBookings] = await Promise.all([
      api<User[]>("/admin/users", {}, session.token),
      api<Salon[]>("/admin/salons", {}, session.token),
      api<Booking[]>("/admin/bookings", {}, session.token),
    ]);
    setUsers(nextUsers);
    setSalons(nextSalons);
    setBookings(nextBookings);
  }, [session.token]);
  useEffect(() => {
    void refresh().catch((reason: unknown) => setError(reason instanceof Error ? reason.message : "Could not load admin data"));
  }, [refresh]);

  const bookingAction = async (booking: Booking, operation: "complete" | "cancel" | "delete") => {
    if (operation === "delete" && !window.confirm("Permanently delete this booking?")) return;
    await action.run(async () => {
      await api(`/admin/bookings/${booking.id}${operation === "delete" ? "" : `/${operation}`}`, {
        method: operation === "delete" ? "DELETE" : "POST",
      }, session.token);
      await refresh();
    }, `Booking ${operation === "complete" ? "completed" : operation === "cancel" ? "cancelled" : "deleted"}`);
  };

  const currentCount = useMemo(() => bookings.filter((booking) => booking.status === "ACTIVE").length, [bookings]);
  const heading = section === "bookings" ? "All bookings" : section === "users" ? "People" : "Salon partners";
  return (
    <main className="dashboard">
      <PageHeading eyebrow="KNAAI CONTROL ROOM" title="The overview." copy="A clear view of your community and the appointments that bring it together." />
      {(error || action.error) && <div className="form-error" role="alert">{error || action.error}</div>}
      <div className="stat-strip">
        <div className="stat-card"><span>People</span><strong>{users.length.toString().padStart(2, "0")}</strong><small>registered accounts</small></div>
        <div className="stat-card"><span>Salon partners</span><strong>{salons.length.toString().padStart(2, "0")}</strong><small>studios on Knaai</small></div>
        <div className="stat-card stat-note"><span>Live appointments</span><strong>{currentCount.toString().padStart(2, "0")}</strong><small>{bookings.length} bookings total</small></div>
      </div>
      <section className="section-block">
        <div className="section-title admin-title"><div><p className="eyebrow muted-eyebrow">COMMUNITY DIRECTORY</p><h2>{heading}</h2></div><div className="admin-tabs">{(["bookings", "users", "salons"] as const).map((tab) => <button key={tab} className={section === tab ? "admin-tab selected" : "admin-tab"} onClick={() => setSection(tab)}>{tab}</button>)}</div></div>
        {section === "bookings" && <div className="booking-list">{bookings.map((booking) => <article key={booking.id} className="booking-row admin-booking-row">
          <div className="booking-date"><strong>{dateLabel(booking.slot.startTime)}</strong><span>{timeLabel(booking.slot.startTime)}</span></div>
          <div className="booking-info"><strong>{booking.user?.name ?? booking.customerName ?? "Customer"} <span className="muted">at</span> {booking.salon.name}</strong><span>{booking.slot.services.map((service) => service.name).join(", ")} · {formatINR(Number(booking.slot.totalPrice))}</span><small>{booking.salon.address}</small></div>
          <span className={`status-pill status-${booking.status.toLowerCase()}`}>{booking.status}</span>
          <div className="row-actions">
            {booking.status === "ACTIVE" && <><button className="text-button" disabled={action.busy} onClick={() => void bookingAction(booking, "complete")}>Complete</button><button className="text-button" disabled={action.busy} onClick={() => void bookingAction(booking, "cancel")}>Cancel</button></>}
            <button className="text-button danger-text" disabled={action.busy} onClick={() => void bookingAction(booking, "delete")}>Delete</button>
          </div>
        </article>)}{!bookings.length && <div className="empty-card">No bookings yet.</div>}</div>}
        {section === "users" && <div className="directory-grid">{users.map((user) => <article className="directory-card" key={user.id}><div className="profile-avatar">{user.name.slice(0, 1).toUpperCase()}</div><div><strong>{user.name}</strong><span>{user.emailId}</span><small>{user.phoneNumber}</small></div></article>)}{!users.length && <div className="empty-card">No users yet.</div>}</div>}
        {section === "salons" && <div className="directory-grid">{salons.map((salon) => <article className="directory-card" key={salon.id}><div className="profile-avatar">{salon.name.slice(0, 1).toUpperCase()}</div><div><strong>{salon.name}</strong><span>{salon.address}</span><small>{salon.emailId} · {salon.chairs} chair{salon.chairs === 1 ? "" : "s"}</small></div></article>)}{!salons.length && <div className="empty-card">No salons yet.</div>}</div>}
      </section>
    </main>
  );
}

export default App;
