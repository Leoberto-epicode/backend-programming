package com.pawledger.animal;

import com.pawledger.animal.AnimalModels.AnimalResponse;
import com.pawledger.animal.AnimalModels.CreateCatRequest;
import com.pawledger.animal.AnimalModels.CreateDogRequest;
import com.pawledger.animal.AnimalModels.CreateExoticRequest;
import com.pawledger.animal.AnimalModels.UpdateAnimalRequest;
import com.pawledger.common.auth.CurrentUserAccessor;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.config.ApiPaths;
import com.pawledger.web.Responses;
import java.math.BigDecimal;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.HttpStatus;

/**
 * Animal endpoints.
 */
@RestController
public class AnimalController {

    private final AnimalService animalService;
    private final CurrentUserAccessor currentUserAccessor;
    private final Responses responses;

    /**
     * Creates the controller.
     *
     * @param animalService animal service
     * @param currentUserAccessor current user
     * @param responses response helper
     */
    public AnimalController(AnimalService animalService, CurrentUserAccessor currentUserAccessor, Responses responses) {
        this.animalService = animalService;
        this.currentUserAccessor = currentUserAccessor;
        this.responses = responses;
    }

    /**
     * Registers a dog.
     *
     * @param request dog payload
     * @return created dog
     */
    @PostMapping(ApiPaths.DOGS)
    public ResponseEntity<AnimalResponse> createDog(@RequestBody CreateDogRequest request) {
        AnimalResponse created = animalService.createDog(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.ANIMALS, created.id(), created);
    }

    /**
     * Registers a cat.
     *
     * @param request cat payload
     * @return created cat
     */
    @PostMapping(ApiPaths.CATS)
    public ResponseEntity<AnimalResponse> createCat(@RequestBody CreateCatRequest request) {
        AnimalResponse created = animalService.createCat(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.ANIMALS, created.id(), created);
    }

    /**
     * Registers an exotic pet.
     *
     * @param request exotic payload
     * @return created pet
     */
    @PostMapping(ApiPaths.EXOTICS)
    public ResponseEntity<AnimalResponse> createExotic(@RequestBody CreateExoticRequest request) {
        AnimalResponse created = animalService.createExotic(currentUserAccessor.requireUserId(), request);
        return responses.created(ApiPaths.ANIMALS, created.id(), created);
    }

    /**
     * Lists animals.
     *
     * @param type optional type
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
    @GetMapping(ApiPaths.ANIMALS)
    public PageResponse<AnimalResponse> list(
            @RequestParam(required = false) String type,
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minWeight,
            @RequestParam(required = false) BigDecimal maxWeight,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return animalService.list(currentUserAccessor.requireUserId(), type, ownerId, name, minWeight, maxWeight, page, size, sort, direction);
    }

    /**
     * Lists dogs.
     *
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
    @GetMapping(ApiPaths.DOGS)
    public PageResponse<AnimalResponse> listDogs(
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) String breed,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minWeight,
            @RequestParam(required = false) BigDecimal maxWeight,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return animalService.listDogs(currentUserAccessor.requireUserId(), ownerId, breed, name, minWeight, maxWeight, page, size, sort, direction);
    }

    /**
     * Lists cats.
     *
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
    @GetMapping(ApiPaths.CATS)
    public PageResponse<AnimalResponse> listCats(
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) String breed,
            @RequestParam(required = false) Boolean indoorOnly,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minWeight,
            @RequestParam(required = false) BigDecimal maxWeight,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return animalService.listCats(
                currentUserAccessor.requireUserId(),
                ownerId,
                breed,
                indoorOnly,
                name,
                minWeight,
                maxWeight,
                page,
                size,
                sort,
                direction
        );
    }

    /**
     * Lists exotic pets.
     *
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
    @GetMapping(ApiPaths.EXOTICS)
    public PageResponse<AnimalResponse> listExotics(
            @RequestParam(required = false) Long ownerId,
            @RequestParam(required = false) String species,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) BigDecimal minWeight,
            @RequestParam(required = false) BigDecimal maxWeight,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction
    ) {
        return animalService.listExotics(
                currentUserAccessor.requireUserId(),
                ownerId,
                species,
                name,
                minWeight,
                maxWeight,
                page,
                size,
                sort,
                direction
        );
    }

    /**
     * Returns one animal.
     *
     * @param id animal id
     * @return animal
     */
    @GetMapping(ApiPaths.ANIMALS + "/{id}")
    public AnimalResponse get(@PathVariable long id) {
        return animalService.get(currentUserAccessor.requireUserId(), id);
    }

    /**
     * Updates one animal.
     *
     * @param id animal id
     * @param request fields to change
     * @return animal
     */
    @PatchMapping(ApiPaths.ANIMALS + "/{id}")
    public AnimalResponse update(@PathVariable long id, @RequestBody UpdateAnimalRequest request) {
        return animalService.update(currentUserAccessor.requireUserId(), id, request);
    }

    /**
     * Deletes one animal.
     *
     * @param id animal id
     */
    @DeleteMapping(ApiPaths.ANIMALS + "/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        animalService.delete(currentUserAccessor.requireUserId(), id);
    }
}
