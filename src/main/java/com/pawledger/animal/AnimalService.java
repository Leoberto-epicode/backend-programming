package com.pawledger.animal;

import com.pawledger.animal.AnimalModels.AnimalResponse;
import com.pawledger.animal.AnimalModels.CreateCatRequest;
import com.pawledger.animal.AnimalModels.CreateDogRequest;
import com.pawledger.animal.AnimalModels.CreateExoticRequest;
import com.pawledger.animal.AnimalModels.UpdateAnimalRequest;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.common.text.LikePatterns;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.config.AppProperties;
import com.pawledger.integration.breed.BreedCatalog;
import com.pawledger.user.AccessRules;
import com.pawledger.user.RoleName;
import com.pawledger.user.User;
import com.pawledger.user.UserService;
import com.pawledger.validation.InputConstraints;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Animal registration and search.
 */
@Service
public class AnimalService {

    private static final Logger log = LoggerFactory.getLogger(AnimalService.class);

    private final AnimalRepository animalRepository;
    private final DogRepository dogRepository;
    private final CatRepository catRepository;
    private final ExoticPetRepository exoticPetRepository;
    private final UserService userService;
    private final AccessRules accessRules;
    private final BreedCatalog breedCatalog;
    private final DogSizeClassifier dogSizeClassifier;
    private final AnimalMapper animalMapper;
    private final AnimalAppointmentLookup appointmentLookup;
    private final InputConstraints constraints;
    private final TextNormalizer textNormalizer;
    private final LikePatterns likePatterns;
    private final PageRequestFactory pageRequestFactory;
    private final AppProperties properties;
    private final Clock clock;

    /**
     * Creates the service.
     *
     * @param animalRepository animal repository
     * @param dogRepository dog repository
     * @param catRepository cat repository
     * @param exoticPetRepository exotic repository
     * @param userService user service
     * @param accessRules role checks
     * @param breedCatalog breed catalog
     * @param dogSizeClassifier size classifier
     * @param animalMapper mapper
     * @param appointmentLookup appointment lookup
     * @param constraints input constraints
     * @param textNormalizer text normalizer
     * @param likePatterns like helper
     * @param pageRequestFactory page factory
     * @param properties application properties
     * @param clock clock
     */
    public AnimalService(
            AnimalRepository animalRepository,
            DogRepository dogRepository,
            CatRepository catRepository,
            ExoticPetRepository exoticPetRepository,
            UserService userService,
            AccessRules accessRules,
            BreedCatalog breedCatalog,
            DogSizeClassifier dogSizeClassifier,
            AnimalMapper animalMapper,
            AnimalAppointmentLookup appointmentLookup,
            InputConstraints constraints,
            TextNormalizer textNormalizer,
            LikePatterns likePatterns,
            PageRequestFactory pageRequestFactory,
            AppProperties properties,
            Clock clock
    ) {
        this.animalRepository = animalRepository;
        this.dogRepository = dogRepository;
        this.catRepository = catRepository;
        this.exoticPetRepository = exoticPetRepository;
        this.userService = userService;
        this.accessRules = accessRules;
        this.breedCatalog = breedCatalog;
        this.dogSizeClassifier = dogSizeClassifier;
        this.animalMapper = animalMapper;
        this.appointmentLookup = appointmentLookup;
        this.constraints = constraints;
        this.textNormalizer = textNormalizer;
        this.likePatterns = likePatterns;
        this.pageRequestFactory = pageRequestFactory;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Registers a dog.
     *
     * @param actorId caller id
     * @param request dog payload
     * @return created dog
     */
    @Transactional
    public AnimalResponse createDog(long actorId, CreateDogRequest request) {
        User owner = resolveOwner(requireActor(actorId), request.ownerId());
        String name = textNormalizer.collapse(request.name());
        String microchip = textNormalizer.blankToNull(request.microchip());
        List<FieldViolation> violations = sharedViolations(name, request.birthDate(), request.sex(), request.weightKg(), microchip);
        String breed = textNormalizer.collapse(request.breed());
        constraints.freeText("breed", breed, true, constraints.input().breedMaxLength(), violations);
        constraints.finish(violations);
        requireUniqueMicrochip(microchip, null);
        String canonical = breedCatalog.requireDogBreed(breed);
        Dog dog = new Dog(
                name,
                request.birthDate(),
                request.sex(),
                request.weightKg(),
                microchip,
                owner,
                clock.instant(),
                canonical,
                dogSizeClassifier.classify(request.weightKg())
        );
        dogRepository.save(dog);
        log.info("event=animal_created animalId={} type=DOG ownerId={}", dog.getId(), owner.getId());
        return animalMapper.toResponse(dog);
    }

    /**
     * Registers a cat.
     *
     * @param actorId caller id
     * @param request cat payload
     * @return created cat
     */
    @Transactional
    public AnimalResponse createCat(long actorId, CreateCatRequest request) {
        User owner = resolveOwner(requireActor(actorId), request.ownerId());
        String name = textNormalizer.collapse(request.name());
        String microchip = textNormalizer.blankToNull(request.microchip());
        List<FieldViolation> violations = sharedViolations(name, request.birthDate(), request.sex(), request.weightKg(), microchip);
        String breed = textNormalizer.collapse(request.breed());
        constraints.freeText("breed", breed, true, constraints.input().breedMaxLength(), violations);
        if (request.indoorOnly() == null) {
            violations.add(new FieldViolation("indoorOnly", ErrorCode.REQUIRED));
        }
        constraints.finish(violations);
        requireUniqueMicrochip(microchip, null);
        Cat cat = new Cat(
                name,
                request.birthDate(),
                request.sex(),
                request.weightKg(),
                microchip,
                owner,
                clock.instant(),
                breedCatalog.requireCatBreed(breed),
                request.indoorOnly()
        );
        catRepository.save(cat);
        log.info("event=animal_created animalId={} type=CAT ownerId={}", cat.getId(), owner.getId());
        return animalMapper.toResponse(cat);
    }

    /**
     * Registers an exotic pet.
     *
     * @param actorId caller id
     * @param request exotic payload
     * @return created pet
     */
    @Transactional
    public AnimalResponse createExotic(long actorId, CreateExoticRequest request) {
        User owner = resolveOwner(requireActor(actorId), request.ownerId());
        String name = textNormalizer.collapse(request.name());
        String microchip = textNormalizer.blankToNull(request.microchip());
        String species = textNormalizer.collapse(request.species());
        String enclosure = textNormalizer.collapse(request.enclosureType());
        List<FieldViolation> violations = sharedViolations(name, request.birthDate(), request.sex(), request.weightKg(), microchip);
        constraints.freeText("species", species, true, constraints.input().speciesMaxLength(), violations);
        constraints.freeText("enclosureType", enclosure, true, constraints.input().speciesMaxLength(), violations);
        constraints.finish(violations);
        requireUniqueMicrochip(microchip, null);
        ExoticPet exotic = new ExoticPet(
                name,
                request.birthDate(),
                request.sex(),
                request.weightKg(),
                microchip,
                owner,
                clock.instant(),
                species,
                enclosure
        );
        exoticPetRepository.save(exotic);
        log.info("event=animal_created animalId={} type=EXOTIC ownerId={}", exotic.getId(), owner.getId());
        return animalMapper.toResponse(exotic);
    }

    /**
     * Returns one animal when the caller may see it.
     *
     * @param actorId caller id
     * @param animalId animal id
     * @return animal
     */
    @Transactional(readOnly = true)
    public AnimalResponse get(long actorId, long animalId) {
        Animal animal = requireAnimal(animalId);
        assertCanView(requireActor(actorId), animal);
        return animalMapper.toResponse(animal);
    }

    /**
     * Updates an animal owned by the caller, or any animal when the caller is an administrator.
     *
     * @param actorId caller id
     * @param animalId animal id
     * @param request fields to change
     * @return updated animal
     */
    @Transactional
    public AnimalResponse update(long actorId, long animalId, UpdateAnimalRequest request) {
        User actor = requireActor(actorId);
        Animal animal = requireAnimal(animalId);
        assertCanManage(actor, animal);
        String name = request.name() == null ? animal.getName() : textNormalizer.collapse(request.name());
        LocalDate birthDate = request.birthDate() == null ? animal.getBirthDate() : request.birthDate();
        Sex sex = request.sex() == null ? animal.getSex() : request.sex();
        BigDecimal weight = request.weightKg() == null ? animal.getWeightKg() : request.weightKg();
        String microchip = animal.getMicrochip();
        if (request.microchip() != null) {
            microchip = textNormalizer.blankToNull(request.microchip());
        }
        List<FieldViolation> violations = sharedViolations(name, birthDate, sex, weight, microchip);
        User owner = animal.getOwner();
        if (request.ownerId() != null) {
            if (!accessRules.isAdmin(actor)) {
                throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
            }
            owner = requirePetOwner(request.ownerId());
        }
        constraints.finish(violations);
        requireUniqueMicrochip(microchip, animal.getId());
        animal.update(name, birthDate, sex, weight, microchip, owner);
        applySubclass(animal, request, weight);
        log.info("event=animal_updated animalId={}", animal.getId());
        return animalMapper.toResponse(animal);
    }

    /**
     * Deletes an animal that has no appointments.
     *
     * @param actorId caller id
     * @param animalId animal id
     */
    @Transactional
    public void delete(long actorId, long animalId) {
        User actor = requireActor(actorId);
        Animal animal = requireAnimal(animalId);
        assertCanManage(actor, animal);
        if (appointmentLookup.existsForAnimal(animalId)) {
            throw ApiException.conflict(ErrorCode.ANIMAL_HAS_APPOINTMENTS);
        }
        animalRepository.delete(animal);
        log.info("event=animal_deleted animalId={}", animalId);
    }

    /**
     * Lists animals using common filters.
     *
     * @param actorId caller id
     * @param type optional type name
     * @param ownerId optional owner
     * @param name optional name fragment
     * @param minWeight optional minimum weight
     * @param maxWeight optional maximum weight
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @Transactional(readOnly = true)
    public PageResponse<AnimalResponse> list(
            long actorId,
            String type,
            Long ownerId,
            String name,
            BigDecimal minWeight,
            BigDecimal maxWeight,
            Integer page,
            Integer size,
            String sort,
            String direction
    ) {
        Long scopedOwner = scopedOwner(requireActor(actorId), ownerId);
        Page<Animal> result = animalRepository.findAll(
                AnimalSpecifications.animals(typeClass(type), scopedOwner, likePatterns.contains(name), minWeight, maxWeight),
                page(properties.sorting().animals(), page, size, sort, direction)
        );
        return map(result);
    }

    /**
     * Lists dogs with breed and weight filters.
     *
     * @param actorId caller id
     * @param ownerId optional owner
     * @param breed optional breed
     * @param name optional name fragment
     * @param minWeight optional minimum weight
     * @param maxWeight optional maximum weight
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @Transactional(readOnly = true)
    public PageResponse<AnimalResponse> listDogs(
            long actorId,
            Long ownerId,
            String breed,
            String name,
            BigDecimal minWeight,
            BigDecimal maxWeight,
            Integer page,
            Integer size,
            String sort,
            String direction
    ) {
        Long scopedOwner = scopedOwner(requireActor(actorId), ownerId);
        String canonical = breed == null || breed.isBlank() ? null : breedCatalog.requireDogBreed(breed);
        Page<Dog> result = dogRepository.findAll(
                AnimalSpecifications.dogs(scopedOwner, canonical, likePatterns.contains(name), minWeight, maxWeight),
                page(properties.sorting().dogs(), page, size, sort, direction)
        );
        return map(result);
    }

    /**
     * Lists cats with breed and indoor filters.
     *
     * @param actorId caller id
     * @param ownerId optional owner
     * @param breed optional breed
     * @param indoorOnly optional indoor flag
     * @param name optional name fragment
     * @param minWeight optional minimum weight
     * @param maxWeight optional maximum weight
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @Transactional(readOnly = true)
    public PageResponse<AnimalResponse> listCats(
            long actorId,
            Long ownerId,
            String breed,
            Boolean indoorOnly,
            String name,
            BigDecimal minWeight,
            BigDecimal maxWeight,
            Integer page,
            Integer size,
            String sort,
            String direction
    ) {
        Long scopedOwner = scopedOwner(requireActor(actorId), ownerId);
        String canonical = breed == null || breed.isBlank() ? null : breedCatalog.requireCatBreed(breed);
        Page<Cat> result = catRepository.findAll(
                AnimalSpecifications.cats(scopedOwner, canonical, indoorOnly, likePatterns.contains(name), minWeight, maxWeight),
                page(properties.sorting().cats(), page, size, sort, direction)
        );
        return map(result);
    }

    /**
     * Lists exotic pets.
     *
     * @param actorId caller id
     * @param ownerId optional owner
     * @param species optional species fragment
     * @param name optional name fragment
     * @param minWeight optional minimum weight
     * @param maxWeight optional maximum weight
     * @param page page index
     * @param size page size
     * @param sort sort field
     * @param direction sort direction
     * @return page
     */
    @Transactional(readOnly = true)
    public PageResponse<AnimalResponse> listExotics(
            long actorId,
            Long ownerId,
            String species,
            String name,
            BigDecimal minWeight,
            BigDecimal maxWeight,
            Integer page,
            Integer size,
            String sort,
            String direction
    ) {
        Long scopedOwner = scopedOwner(requireActor(actorId), ownerId);
        Page<ExoticPet> result = exoticPetRepository.findAll(
                AnimalSpecifications.exotics(scopedOwner, likePatterns.contains(species), likePatterns.contains(name), minWeight, maxWeight),
                page(properties.sorting().exotics(), page, size, sort, direction)
        );
        return map(result);
    }

    /**
     * Loads an animal or throws not found.
     *
     * @param animalId animal id
     * @return animal
     */
    public Animal requireAnimal(long animalId) {
        return animalRepository.findById(animalId).orElseThrow(() -> ApiException.notFound(ErrorCode.ANIMAL_NOT_FOUND));
    }

    private void applySubclass(Animal animal, UpdateAnimalRequest request, BigDecimal weight) {
        if (animal instanceof Dog dog) {
            if (request.breed() != null) {
                String breed = textNormalizer.collapse(request.breed());
                List<FieldViolation> violations = new ArrayList<>();
                constraints.freeText("breed", breed, true, constraints.input().breedMaxLength(), violations);
                constraints.finish(violations);
                dog.changeBreed(breedCatalog.requireDogBreed(breed));
            }
            dog.changeSizeCategory(dogSizeClassifier.classify(weight));
            return;
        }
        if (animal instanceof Cat cat) {
            if (request.breed() != null) {
                String breed = textNormalizer.collapse(request.breed());
                List<FieldViolation> violations = new ArrayList<>();
                constraints.freeText("breed", breed, true, constraints.input().breedMaxLength(), violations);
                constraints.finish(violations);
                cat.changeBreed(breedCatalog.requireCatBreed(breed));
            }
            if (request.indoorOnly() != null) {
                cat.changeIndoorOnly(request.indoorOnly());
            }
            return;
        }
        if (animal instanceof ExoticPet exotic) {
            if (request.species() != null) {
                String species = textNormalizer.collapse(request.species());
                List<FieldViolation> violations = new ArrayList<>();
                constraints.freeText("species", species, true, constraints.input().speciesMaxLength(), violations);
                constraints.finish(violations);
                exotic.changeSpecies(species);
            }
            if (request.enclosureType() != null) {
                String enclosure = textNormalizer.collapse(request.enclosureType());
                List<FieldViolation> violations = new ArrayList<>();
                constraints.freeText("enclosureType", enclosure, true, constraints.input().speciesMaxLength(), violations);
                constraints.finish(violations);
                exotic.changeEnclosureType(enclosure);
            }
        }
    }

    private List<FieldViolation> sharedViolations(
            String name,
            LocalDate birthDate,
            Sex sex,
            BigDecimal weight,
            String microchip
    ) {
        List<FieldViolation> violations = new ArrayList<>();
        constraints.personName("name", name, violations);
        constraints.birthDate("birthDate", birthDate, LocalDate.now(clock), violations);
        if (sex == null) {
            violations.add(new FieldViolation("sex", ErrorCode.REQUIRED));
        }
        constraints.weight("weightKg", weight, properties.animals().weightMaxKg(), violations);
        if (microchip != null) {
            constraints.freeText("microchip", microchip, true, constraints.input().microchipMaxLength(), violations);
        }
        return violations;
    }

    private void requireUniqueMicrochip(String microchip, Long currentId) {
        if (microchip == null) {
            return;
        }
        Animal existing = animalRepository.findByMicrochip(microchip).orElse(null);
        if (existing == null) {
            return;
        }
        if (currentId != null && currentId.equals(existing.getId())) {
            return;
        }
        throw ApiException.conflict(ErrorCode.MICROCHIP_IN_USE);
    }

    private User resolveOwner(User actor, Long requestedOwnerId) {
        if (!accessRules.isAdmin(actor) && !accessRules.hasRole(actor, RoleName.PET_OWNER)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (!accessRules.isAdmin(actor) && requestedOwnerId != null && !requestedOwnerId.equals(actor.getId())) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (accessRules.isAdmin(actor) && requestedOwnerId == null) {
            throw ApiException.badRequest(ErrorCode.OWNER_REQUIRED);
        }
        if (accessRules.isAdmin(actor)) {
            return requirePetOwner(requestedOwnerId);
        }
        return actor;
    }

    private User requirePetOwner(Long ownerId) {
        User owner = userService.requireUser(ownerId);
        if (!owner.isEnabled() || !owner.hasRole(RoleName.PET_OWNER)) {
            throw ApiException.badRequest(ErrorCode.OWNER_REQUIRED);
        }
        return owner;
    }

    private Long scopedOwner(User actor, Long requestedOwnerId) {
        if (accessRules.isAdmin(actor) || accessRules.hasRole(actor, RoleName.VETERINARIAN)) {
            return requestedOwnerId;
        }
        if (!accessRules.hasRole(actor, RoleName.PET_OWNER)) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        if (requestedOwnerId != null && !requestedOwnerId.equals(actor.getId())) {
            throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
        }
        return actor.getId();
    }

    private void assertCanView(User actor, Animal animal) {
        if (accessRules.isAdmin(actor) || accessRules.hasRole(actor, RoleName.VETERINARIAN)) {
            return;
        }
        if (animal.getOwner().getId().equals(actor.getId())) {
            return;
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }

    private void assertCanManage(User actor, Animal animal) {
        if (accessRules.isAdmin(actor)) {
            return;
        }
        if (accessRules.hasRole(actor, RoleName.PET_OWNER) && animal.getOwner().getId().equals(actor.getId())) {
            return;
        }
        throw ApiException.forbidden(ErrorCode.ACCESS_DENIED);
    }

    private Class<? extends Animal> typeClass(String type) {
        if (type == null || type.isBlank()) {
            return null;
        }
        if ("DOG".equalsIgnoreCase(type)) {
            return Dog.class;
        }
        if ("CAT".equalsIgnoreCase(type)) {
            return Cat.class;
        }
        if ("EXOTIC".equalsIgnoreCase(type)) {
            return ExoticPet.class;
        }
        throw ApiException.badRequest(ErrorCode.UNSUPPORTED_ANIMAL);
    }

    private User requireActor(long actorId) {
        return userService.requireUser(actorId);
    }

    private <T extends Animal> PageResponse<AnimalResponse> map(Page<T> result) {
        List<AnimalResponse> items = new ArrayList<>();
        for (T animal : result.getContent()) {
            items.add(animalMapper.toResponse(animal));
        }
        return new PageResponse<>(items, result.getNumber(), result.getSize(), result.getTotalElements(), result.getTotalPages());
    }

    private Pageable page(AppProperties.ResourceSort sort, Integer page, Integer size, String sortField, String direction) {
        return pageRequestFactory.create(
                page,
                size,
                properties.pagination().defaultPage(),
                properties.pagination().defaultSize(),
                properties.pagination().maxSize(),
                sortField,
                direction,
                Set.copyOf(sort.allowed()),
                sort.defaultField(),
                properties.pagination().defaultDirection()
        );
    }
}
