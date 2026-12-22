package com.pawledger.animal;

import com.pawledger.animal.AnimalModels.AnimalResponse;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import org.springframework.stereotype.Component;

/**
 * Maps animals to one response shape.
 */
@Component
public final class AnimalMapper {

    /**
     * Creates the mapper.
     */
    public AnimalMapper() {
    }

    /**
     * Maps an animal, including subclass fields.
     *
     * @param animal animal
     * @return response
     */
    public AnimalResponse toResponse(Animal animal) {
        String type = null;
        String breed = null;
        String sizeCategory = null;
        Boolean indoorOnly = null;
        String species = null;
        String enclosureType = null;
        if (animal instanceof Dog dog) {
            type = "DOG";
            breed = dog.getBreed();
            sizeCategory = dog.getSizeCategory();
        }
        if (animal instanceof Cat cat) {
            type = "CAT";
            breed = cat.getBreed();
            indoorOnly = cat.isIndoorOnly();
        }
        if (animal instanceof ExoticPet exotic) {
            type = "EXOTIC";
            species = exotic.getSpecies();
            enclosureType = exotic.getEnclosureType();
        }
        if (type == null) {
            throw ApiException.internal(ErrorCode.UNSUPPORTED_ANIMAL);
        }
        return new AnimalResponse(
                animal.getId(),
                type,
                animal.getName(),
                animal.getBirthDate(),
                animal.getSex(),
                animal.getWeightKg(),
                animal.getMicrochip(),
                animal.getOwner().getId(),
                animal.getCreatedAt(),
                breed,
                sizeCategory,
                indoorOnly,
                species,
                enclosureType
        );
    }
}
