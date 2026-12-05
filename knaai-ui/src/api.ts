export type Role = "USER" | "SALON" | "ADMIN";

export type AuthSession = {
  token: string;
  role: Role;
  accountId: string;
};

export type User = {
  id: string;
  name: string;
  phoneNumber: string;
  emailId: string;
};

export type Salon = {
  id: string;
  name: string;
  phoneNumber: string;
  emailId: string;
  address: string;
  latitude: number;
  longitude: number;
  chairs: number;
};

export type Service = {
  id: string;
  name: string;
  price: number;
  durationMinutes: number;
};

export type Slot = {
  id: string;
  startTime: string;
  endTime: string;
  services: Service[];
  chairNumber: number;
  durationMinutes: number;
  totalPrice: number;
};

export type ChairAvailability = {
  chairNumber: number;
  workingHourStart: string;
  workingHourEnd: string;
  bookings: { startTime: string; endTime: string }[];
};

export type Booking = {
  id: string;
  user: User | null;
  customerName: string | null;
  customerPhone: string | null;
  salon: Salon;
  slot: Slot;
  status: "ACTIVE" | "CANCELLED" | "COMPLETED";
  createdAt: string;
};

export type AppointmentRequest = {
  salonId: string;
  chairNumber: number;
  startTime: string;
  serviceIds: string[];
};

export function availableStarts(
  chair: ChairAvailability,
  durationMinutes: number,
  intervalMinutes = 15,
): string[] {
  const start = Date.parse(chair.workingHourStart);
  const end = Date.parse(chair.workingHourEnd);
  const duration = durationMinutes * 60_000;
  const first = Math.ceil(Math.max(start, Date.now()) / (intervalMinutes * 60_000)) * intervalMinutes * 60_000;
  const starts: string[] = [];
  for (let time = first; time + duration <= end; time += intervalMinutes * 60_000) {
    const timeEnd = time + duration;
    if (!chair.bookings.some((booking) =>
      time < Date.parse(booking.endTime) && timeEnd > Date.parse(booking.startTime))) {
      const offset = chair.workingHourStart.match(/([+-]\d{2}:\d{2}|Z)$/)?.[1] ?? "Z";
      const offsetMinutes = offset === "Z" ? 0
        : (offset[0] === "+" ? 1 : -1) * (Number(offset.slice(1, 3)) * 60 + Number(offset.slice(4, 6)));
      const localTime = new Date(time + offsetMinutes * 60_000).toISOString().slice(0, 19);
      starts.push(`${localTime}${offset}`);
    }

  }
  return starts;
}

export function localDateTime(date: string, time: string): string {
  const offsetMinutes = -new Date(`${date}T${time}`).getTimezoneOffset();
  const sign = offsetMinutes >= 0 ? "+" : "-";
  const absoluteOffset = Math.abs(offsetMinutes);
  const offset = `${sign}${String(Math.floor(absoluteOffset / 60)).padStart(2, "0")}:${String(absoluteOffset % 60).padStart(2, "0")}`;
  return `${date}T${time}:00${offset}`;
}

export function formatINR(amount: number): string {
  return new Intl.NumberFormat("en-IN", {
    style: "currency",
    currency: "INR",
    maximumFractionDigits: 2,
  }).format(amount);
}

const API_ROOT = `${(import.meta.env.VITE_API_BASE_URL ?? "").replace(/\/+$/, "")}/api`;

export async function api<T>(
  path: string,
  options: RequestInit = {},
  token?: string,
): Promise<T> {
  const headers = new Headers(options.headers);
  if (options.body && !headers.has("Content-Type")) {
    headers.set("Content-Type", "application/json");
  }
  if (token) headers.set("Authorization", `Bearer ${token}`);

  const response = await fetch(`${API_ROOT}${path}`, { ...options, headers });
  if (!response.ok) {
    let message = `Request failed (${response.status})`;
    try {
      const body = (await response.json()) as { message?: string; detail?: string };
      message = body.message ?? body.detail ?? message;
    } catch {
      // Some successful and error responses intentionally have no JSON body.
    }
    throw new Error(message);
  }
  if (response.status === 204) return undefined as T;
  return (await response.json()) as T;
}

export function jsonBody(value: unknown): string {
  return JSON.stringify(value);
}

export function dateOnly(date: Date): string {
  const year = date.getFullYear();
  const month = String(date.getMonth() + 1).padStart(2, "0");
  const day = String(date.getDate()).padStart(2, "0");
  return `${year}-${month}-${day}`;
}

export function timeLabel(value: string): string {
  return new Date(value).toLocaleTimeString([], { hour: "numeric", minute: "2-digit" });
}

export function dateLabel(value: string): string {
  return new Date(value).toLocaleDateString([], {
    month: "short",
    day: "numeric",
    year: "numeric",
  });
}
