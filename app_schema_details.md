I am creating a backend to expose endpoints for Users and Salon
I have given the schema for all the entities
Use the details to create proper entities, DTO, validations, Exception handling, Service, Repository in this spring boot application with h2 database. Dependencies to to used latest LTS

User can
- Browse Salon based on geolocation range
- Check Salon details
 - services offered with prices, number of serviceable slots, already booked slots for any day
- Book slots with services (allow only one active slot booking or one consecutive range of slots for a user)
- Cancel/Delete/Update any Slot or range of slots Booking done
- See User profile
 - Previous and current bookings details
  - Salon Name
  - Salon geolocation
  - Salon Address
  - Booked Slot, Service and price

Salon can
- Check user bookings 
- Add new bookings
- Update it's own bookings
- delete it's own booking
- Fulfil Service and clear user and it's own booking in the queue
- Update serviceable list of slots for each chair
- See it's own profile 
 - Old and new bookings details
  - User Name
  - Booked Slot, Service and price

## Current-day chair availability and appointments

- Salon availability is configured per chair for today's date only. Each configured chair has a start and end time; an update that excludes an active booking is rejected.
- Services belong to a salon and have a price and duration in minutes. Clients may select several services from the same salon for one appointment.
- Appointment duration is the sum of selected service durations, and the total price is the sum of their salon-specific prices.
- A booking selects one chair and a future start time today. The API computes the end time and rejects times outside chair hours or overlapping active bookings.
- `GET /api/salons/{id}/availability?date=YYYY-MM-DD` returns each configured chair's working hours and busy intervals. `PUT /api/salons/{id}/availability` replaces today's chair hours.
- `POST /api/bookings` creates a user appointment with `{ salonId, chairNumber, startTime, serviceIds }`. `POST /api/bookings/salons/{salonId}` creates a salon walk-in appointment with those fields plus `customerName` and `customerPhone`.
- Users and salon owners can reschedule active appointments with `PUT /api/bookings/{bookingId}` and `PUT /api/bookings/salons/{salonId}/{bookingId}` respectively, using the same appointment fields.



User Schema
 - Name: String
 - Id: uuid
 - PhoneNumber: number
 - EmailId: email

Salon Schema
 - Name: string
 - Id: uuid
 - PhoneNumber: number // 10 digit
 - emailId: email
 - Address: string
 - geolocation: coordinates

Salon Availability
 - id: uuid
 - salonId: uuid
 - ChairId: number
 - WorkingHourStart: DateTime
 - WorkingHourEnd: DateTime
 - BookedQueue: <List<Booking>>

Slot Schema
 - Id: uuid
 - StartTime: DateTime
 - EndTime: DateTime
 - Service: List<Service>

Service Schema
 - Id: uuid
 - SalonId: uuid
 - Name: string
 - Price: number
 - duration: milliseconds

Booking Schema
 - Id: uuid
 - User: User Id
 - Salon: SalonId
 - Slot: Slot Id