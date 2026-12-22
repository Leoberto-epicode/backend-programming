package com.pawledger.animal;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

/**
 * Animal persistence.
 */
public interface AnimalRepository extends JpaRepository<Animal, Long>, JpaSpecificationExecutor<Animal> {

    /**
     * Returns whether a microchip is already stored.
     *
     * @param microchip microchip
     * @return true when it exists
     */
    boolean existsByMicrochip(String microchip);

    /**
     * Finds an animal by microchip.
     *
     * @param microchip microchip
     * @return animal, or empty
     */
    java.util.Optional<Animal> findByMicrochip(String microchip);

    /**
     * Counts animals grouped by the joined-inheritance discriminator.
     *
     * @return one row per stored type
     */
    @Query(value = """
            select animal_type as animalType, count(*) as animalCount
            from animals
            group by animal_type
            order by animal_type
            """, nativeQuery = true)
    List<AnimalCensusView> countByType();

    /**
     * Native census row.
     */
    interface AnimalCensusView {

        /**
         * Returns the discriminator.
         *
         * @return animal type
         */
        String getAnimalType();

        /**
         * Returns the number of animals.
         *
         * @return count
         */
        long getAnimalCount();
    }
}
