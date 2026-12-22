package com.pawledger.integration.breed;

import com.pawledger.config.ApiPaths;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * External breed catalogs.
 */
@RestController
public class BreedController {

    private final BreedCatalog breedCatalog;

    /**
     * Creates the controller.
     *
     * @param breedCatalog breed catalog
     */
    public BreedController(BreedCatalog breedCatalog) {
        this.breedCatalog = breedCatalog;
    }

    /**
     * Returns dog breeds.
     *
     * @return canonical names
     */
    @GetMapping(ApiPaths.DOG_BREEDS)
    public List<String> dogs() {
        return breedCatalog.dogBreeds();
    }

    /**
     * Returns cat breeds.
     *
     * @return canonical names
     */
    @GetMapping(ApiPaths.CAT_BREEDS)
    public List<String> cats() {
        return breedCatalog.catBreeds();
    }
}
