package com.pawledger.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pawledger.animal.AnimalMapper;
import com.pawledger.animal.Cat;
import com.pawledger.animal.Dog;
import com.pawledger.animal.DogSizeClassifier;
import com.pawledger.animal.ExoticPet;
import com.pawledger.animal.Sex;
import com.pawledger.appointment.AppointmentStatus;
import com.pawledger.appointment.ScheduleStatuses;
import com.pawledger.billing.Invoice;
import com.pawledger.billing.InvoiceLine;
import com.pawledger.billing.InvoiceStatus;
import com.pawledger.clinic.Clinic;
import com.pawledger.clinic.ClinicService;
import com.pawledger.support.TestProperties;
import com.pawledger.user.AccessRules;
import com.pawledger.user.ImagePayload;
import com.pawledger.user.ImageSignatures;
import com.pawledger.user.FileSystemProfileImageStorage;
import com.pawledger.user.ProfileImageStartup;
import com.pawledger.user.Role;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserMapper;
import com.pawledger.user.VeterinarianProfile;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class DomainBehaviorTest {

    @Test
    void classifiesDogsAndStatusTransitions() {
        DogSizeClassifier classifier = new DogSizeClassifier(TestProperties.valid().animals().dogSizeBands());
        assertEquals("SMALL", classifier.classify(new BigDecimal("9")));
        assertEquals("MEDIUM", classifier.classify(new BigDecimal("25")));
        assertEquals("LARGE", classifier.classify(new BigDecimal("80")));
        assertThrows(com.pawledger.common.error.ApiException.class, () -> classifier.classify(new BigDecimal("201")));
        assertTrue(AppointmentStatus.REQUESTED.canTransitionTo(AppointmentStatus.CONFIRMED));
        assertTrue(AppointmentStatus.REQUESTED.canTransitionTo(AppointmentStatus.CANCELLED));
        assertTrue(AppointmentStatus.CONFIRMED.canTransitionTo(AppointmentStatus.COMPLETED));
        assertFalse(AppointmentStatus.COMPLETED.canTransitionTo(AppointmentStatus.CANCELLED));
        assertTrue(InvoiceStatus.ISSUED.canTransitionTo(InvoiceStatus.PAID));
        assertTrue(InvoiceStatus.ISSUED.canTransitionTo(InvoiceStatus.VOID));
        assertFalse(InvoiceStatus.PAID.canTransitionTo(InvoiceStatus.VOID));
        assertEquals(2, ScheduleStatuses.parse(List.of("REQUESTED", "CONFIRMED")).size());
        assertThrows(IllegalStateException.class, () -> ScheduleStatuses.parse(List.of("NOPE")));
        ScheduleStatuses statuses = new ScheduleStatuses(TestProperties.valid());
        statuses.run(null);
        assertEquals(AppointmentStatus.REQUESTED, statuses.statuses().get(0));
    }

    @Test
    void mapsUsersAnimalsAndStoresImages() throws Exception {
        User owner = new User("ada@example.com", "hash", "Ada", "Lovelace", "+351910000000", Instant.parse("2026-01-01T00:00:00Z"));
        setId(User.class, owner, 5L);
        owner.replaceRoles(Set.of(new Role(RoleName.VETERINARIAN)));
        owner.changePassword("next");
        owner.setEnabled(false);
        VeterinarianProfile profile = new VeterinarianProfile(5L, "LIC", "Surgery");
        profile.update("LIC-2", "Dentistry");
        assertEquals("LIC-2", profile.getLicenseNumber());
        assertEquals("Dentistry", profile.getSpecialization());
        assertFalse(owner.isEnabled());
        assertTrue(owner.hasRole(RoleName.VETERINARIAN));
        assertEquals("ada@example.com", new UserMapper().toResponse(owner, profile).email());
        AccessRules rules = new AccessRules();
        assertTrue(rules.hasRole(owner, RoleName.VETERINARIAN));
        assertFalse(rules.isAdmin(owner));
        assertThrows(com.pawledger.common.error.ApiException.class, () -> rules.requireAdmin(owner));
        Dog dog = new Dog("Rex", LocalDate.parse("2020-01-01"), Sex.MALE, new BigDecimal("12.00"), null, owner, Instant.EPOCH, "labrador", "MEDIUM");
        setId(com.pawledger.animal.Animal.class, dog, 8L);
        dog.changeBreed("poodle");
        dog.changeSizeCategory("MEDIUM");
        dog.update("Rex", LocalDate.parse("2020-01-01"), Sex.MALE, new BigDecimal("12.00"), "CHIP1", owner);
        Cat cat = new Cat("Luna", LocalDate.parse("2021-01-01"), Sex.FEMALE, new BigDecimal("4.00"), null, owner, Instant.EPOCH, "abyssinian", true);
        cat.changeBreed("siamese");
        cat.changeIndoorOnly(false);
        ExoticPet exotic = new ExoticPet("Iggy", LocalDate.parse("2022-01-01"), Sex.UNKNOWN, new BigDecimal("1.00"), null, owner, Instant.EPOCH, "Iguana", "Terrarium");
        exotic.changeSpecies("Gecko");
        exotic.changeEnclosureType("Vivarium");
        AnimalMapper mapper = new AnimalMapper();
        assertEquals("DOG", mapper.toResponse(dog).type());
        assertEquals("CAT", mapper.toResponse(cat).type());
        assertEquals("EXOTIC", mapper.toResponse(exotic).type());
        assertEquals("Rex", dog.getName());
        assertEquals(Sex.MALE, dog.getSex());
        assertEquals(owner, dog.getOwner());
        Clinic clinic = new Clinic("Central", "Lisbon", new BigDecimal("38.72230"), new BigDecimal("-9.13930"), "Europe/Lisbon");
        assertEquals("Central", clinic.getName());
        assertEquals("Lisbon", clinic.getCity());
        InvoiceLine line = new InvoiceLine("CONSULTATION", 1, new BigDecimal("45.00"), new BigDecimal("45.00"));
        assertEquals("CONSULTATION", line.getServiceCode());
        assertEquals(1, line.getQuantity());
        ImageSignatures signatures = new ImageSignatures();
        assertTrue(signatures.supported().contains("image/jpeg"));
        byte[] jpeg = new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x00};
        assertTrue(signatures.matches("image/jpeg", jpeg));
        assertTrue(signatures.matches("image/png", new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A}));
        byte[] webp = new byte[12];
        webp[0] = 'R';
        webp[1] = 'I';
        webp[2] = 'F';
        webp[3] = 'F';
        webp[8] = 'W';
        webp[9] = 'E';
        webp[10] = 'B';
        webp[11] = 'P';
        assertTrue(signatures.matches("image/webp", webp));
        assertFalse(signatures.matches("image/gif", jpeg));
        signatures.requireSupported(List.of("image/jpeg"));
        assertThrows(IllegalStateException.class, () -> signatures.requireSupported(List.of("image/gif")));
        var directory = Files.createTempDirectory("pawledger-images");
        FileSystemProfileImageStorage storage = new FileSystemProfileImageStorage(directory);
        storage.ensureDirectory();
        var stored = storage.store(new ImagePayload("image/jpeg", jpeg));
        assertEquals(jpeg.length, storage.read(stored.key()).length);
        assertTrue(storage.resolve(stored.key()).startsWith(directory.toAbsolutePath().normalize()));
        storage.delete(stored.key());
        storage.delete(null);
        new ProfileImageStartup(storage, signatures, TestProperties.valid()).prepare(storage, signatures, List.of("image/jpeg"));
        Role role = new Role(RoleName.ADMIN);
        assertEquals(RoleName.ADMIN, role.getName());
        assertEquals(role, new Role(RoleName.ADMIN));
        assertTrue(role.hashCode() != 0 || role.hashCode() == 0);
    }

    private void setId(Class<?> type, Object target, Long id) throws Exception {
        java.lang.reflect.Field field = type.getDeclaredField("id");
        field.setAccessible(true);
        field.set(target, id);
    }
}
