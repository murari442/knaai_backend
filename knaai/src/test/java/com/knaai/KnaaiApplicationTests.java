package com.knaai;

import com.knaai.entity.Salon;
import com.knaai.entity.Slot;
import com.knaai.dto.ServiceRequest;
import com.knaai.dto.AvailabilityRequest;
import com.knaai.dto.ChairHoursRequest;
import com.knaai.dto.AppointmentRequest;
import com.knaai.dto.WalkInBookingRequest;
import com.knaai.entity.User;
import com.knaai.exception.ConflictException;
import com.knaai.repository.SalonRepository;
import com.knaai.repository.SlotRepository;
import com.knaai.repository.UserRepository;
import com.knaai.service.SalonService;
import com.knaai.service.BookingService;
import com.knaai.config.DemoAccountSeeder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class KnaaiApplicationTests {

	@Autowired
	private SalonRepository salons;

	@Autowired
	private SlotRepository slots;

	@Autowired
	private SalonService salonService;

	@Autowired
	private BookingService bookingService;

	@Autowired
	private UserRepository users;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void contextLoads() {
	}

	@Test
	void addSlotDoesNotRequireInitializingDetachedSalonSlots() {
		Salon salon = new Salon();
		salon.setName("Test Salon");
		salon.setPhoneNumber("1234567890");
		salon.setEmailId("test-" + UUID.randomUUID() + "@example.com");
		salon.setAddress("Test address");
		salon.setLatitude(BigDecimal.ZERO);
		salon.setLongitude(BigDecimal.ZERO);
		salon.setChairs(1);
		salon.setPassword("unused-test-password");
		salon = salons.save(salon);

		com.knaai.entity.Service service = salonService.addService(
			salon.getId(), new ServiceRequest("Haircut", BigDecimal.TEN));
		Assertions.assertEquals(1, salonService.services(salon.getId()).size());
		Assertions.assertEquals(service.getId(), salonService.services(salon.getId()).get(0).getId());

		OffsetDateTime start = OffsetDateTime.now().plusDays(1);
		Slot slot = salonService.addSlot(salon.getId(), service.getId(), start, start.plusHours(1));
		Slot persistedSlot = slots.findById(slot.getId()).orElseThrow();

		Assertions.assertEquals(salon.getId(), persistedSlot.getSalon().getId());
		Assertions.assertEquals(salon.getId(), salonService.get(salon.getId()).getId());
		Assertions.assertFalse(salonService.near(0.0, 0.0, 10.0).isEmpty());
		Assertions.assertEquals(1, salonService.slots(salon.getId()).size());
	}

	@Test
	void appointmentCombinesServicesAndBooksOneChairForTheSummedDuration() {
		Salon salon = createSalon(2);
		var cut = salonService.addService(salon.getId(), new ServiceRequest("Cut", new BigDecimal("30.00"), 30));
		var color = salonService.addService(salon.getId(), new ServiceRequest("Color", new BigDecimal("45.50"), 60));
		OffsetDateTime now = OffsetDateTime.now().withSecond(0).withNano(0);
		OffsetDateTime start = now.plusMinutes(10);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(5)),
			new ChairHoursRequest(2, now.plusMinutes(1), now.plusHours(5))
		)));
		User user = createUser();

		var booking = bookingService.create(user.getId(), new AppointmentRequest(salon.getId(), 2,
			start, List.of(cut.getId(), color.getId())));

		Assertions.assertEquals(2, booking.getSlot().getChairNumber());
		Assertions.assertEquals(90, booking.getSlot().getDurationMinutes());
		Assertions.assertEquals(new BigDecimal("75.50"), booking.getSlot().getTotalPrice());
		Assertions.assertEquals(start.plusMinutes(90), booking.getSlot().getEndTime());
		Assertions.assertEquals(2, booking.getSlot().getServices().size());
		Assertions.assertThrows(ConflictException.class, () -> bookingService.create(createUser().getId(),
			new AppointmentRequest(salon.getId(), 1, start.plusDays(1), List.of(cut.getId()))));
	}

	@Test
	void overlappingAppointmentsCannotUseTheSameChair() {
		Salon salon = createSalon(1);
		var service = salonService.addService(salon.getId(), new ServiceRequest("Cut", BigDecimal.TEN, 45));
		OffsetDateTime now = OffsetDateTime.now().withSecond(0).withNano(0);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(5))
		)));
		User firstUser = createUser();
		User secondUser = createUser();
		OffsetDateTime start = now.plusMinutes(10);
		bookingService.create(firstUser.getId(), new AppointmentRequest(salon.getId(), 1,
			start, List.of(service.getId())));

		Assertions.assertThrows(ConflictException.class, () -> bookingService.create(secondUser.getId(),
			new AppointmentRequest(salon.getId(), 1, start.plusMinutes(15), List.of(service.getId()))));
	}

	@Test
	void demoAccountsAreSeededForNonProductionRuns() {
		Assertions.assertTrue(users.findByEmailId(DemoAccountSeeder.USER_EMAIL)
			.filter(user -> passwordEncoder.matches("password", user.getPassword())).isPresent());
		Salon demoSalon = salons.findByEmailId(DemoAccountSeeder.SALON_EMAIL)
			.filter(salon -> passwordEncoder.matches("password", salon.getPassword())).orElseThrow();
		Assertions.assertTrue(salonService.near(12.9393122, 77.6772831, 1).stream()
			.anyMatch(salon -> salon.getId().equals(demoSalon.getId())));
	}

	@Test
	void salonCanUpdateItsOwnServiceDetails() {
		Salon salon = createSalon(1);
		var service = salonService.addService(salon.getId(), new ServiceRequest("Cut", BigDecimal.TEN, 30));

		var updated = salonService.updateService(salon.getId(), service.getId(),
			new ServiceRequest("Deluxe cut", new BigDecimal("25.50"), 45));

		Assertions.assertEquals(service.getId(), updated.getId());
		Assertions.assertEquals("Deluxe cut", updated.getName());
		Assertions.assertEquals(new BigDecimal("25.50"), updated.getPrice());
		Assertions.assertEquals(45, updated.getDurationMinutes());
		Assertions.assertThrows(ConflictException.class, () -> salonService.updateService(
			createSalon(1).getId(), service.getId(), new ServiceRequest("Other", BigDecimal.TEN, 30)));
	}

	@Test
	void chairCountCanGrowButCannotRemoveAChairWithAnActiveBooking() {
		Salon salon = createSalon(2);
		var service = salonService.addService(salon.getId(), new ServiceRequest("Cut", BigDecimal.TEN, 30));
		OffsetDateTime now = OffsetDateTime.now().withSecond(0).withNano(0);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(5)),
			new ChairHoursRequest(2, now.plusMinutes(1), now.plusHours(5))
		)));
		bookingService.create(createUser().getId(), new AppointmentRequest(salon.getId(), 2,
			now.plusMinutes(10), List.of(service.getId())));

		Assertions.assertThrows(ConflictException.class, () -> salonService.updateChairCount(salon.getId(), 1));
		Assertions.assertEquals(3, salonService.updateChairCount(salon.getId(), 3).getChairs());
	}

	@Test
	void removingAnUnusedChairUpdatesTodaysAvailability() {
		Salon salon = createSalon(2);
		OffsetDateTime now = OffsetDateTime.now().withSecond(0).withNano(0);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(5)),
			new ChairHoursRequest(2, now.plusMinutes(1), now.plusHours(5))
		)));

		Assertions.assertEquals(1, salonService.updateChairCount(salon.getId(), 1).getChairs());
		Assertions.assertEquals(List.of(1), salonService.chairAvailability(salon.getId(), LocalDate.now())
			.stream().map(com.knaai.dto.ChairAvailability::chairNumber).toList());
	}

	@Test
	void availabilityCanBeUpdatedAfterAddingAndRemovingChairs() {
		Salon salon = createSalon(1);
		OffsetDateTime now = OffsetDateTime.now().withSecond(0).withNano(0);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(5))
		)));

		salonService.updateChairCount(salon.getId(), 2);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(6)),
			new ChairHoursRequest(2, now.plusMinutes(1), now.plusHours(6))
		)));
		Assertions.assertEquals(2, salonService.chairAvailability(salon.getId(), LocalDate.now()).size());
		Assertions.assertEquals(now.plusHours(6),
			salonService.chairAvailability(salon.getId(), LocalDate.now()).get(0).workingHourEnd());

		salonService.updateChairCount(salon.getId(), 1);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(7))
		)));
		Assertions.assertEquals(1, salonService.chairAvailability(salon.getId(), LocalDate.now()).size());
		Assertions.assertEquals(now.plusHours(7),
			salonService.chairAvailability(salon.getId(), LocalDate.now()).get(0).workingHourEnd());
	}

	@Test
	void walkInBookingCanOmitCustomerPhone() {
		Salon salon = createSalon(1);
		var service = salonService.addService(salon.getId(), new ServiceRequest("Cut", BigDecimal.TEN, 30));
		OffsetDateTime now = OffsetDateTime.now().withSecond(0).withNano(0);
		salonService.updateAvailability(salon.getId(), new AvailabilityRequest(LocalDate.now(), List.of(
			new ChairHoursRequest(1, now.plusMinutes(1), now.plusHours(5))
		)));

		var booking = bookingService.createWalkIn(salon.getId(),
			new AppointmentRequest(salon.getId(), 1, now.plusMinutes(10), List.of(service.getId())),
			new WalkInBookingRequest("Walk-in customer", null));

		Assertions.assertEquals("Walk-in customer", booking.getCustomerName());
		Assertions.assertNull(booking.getCustomerPhone());
	}

	private Salon createSalon(int chairs) {
		Salon salon = new Salon();
		salon.setName("Booking Test Salon");
		salon.setPhoneNumber("1234567890");
		salon.setEmailId("booking-" + UUID.randomUUID() + "@example.com");
		salon.setAddress("Test address");
		salon.setLatitude(BigDecimal.ZERO);
		salon.setLongitude(BigDecimal.ZERO);
		salon.setChairs(chairs);
		salon.setPassword("unused-test-password");
		return salons.save(salon);
	}

	private User createUser() {
		User user = new User();
		user.setName("Booking Test User");
		user.setPhoneNumber("1234567890");
		user.setEmailId("user-" + UUID.randomUUID() + "@example.com");
		user.setPassword("unused-test-password");
		return users.save(user);
	}

}
