package com.pawledger;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.pawledger")
class PackageCycleTest {

    @ArchTest
    static final ArchRule noPackageCycles = slices().matching("com.pawledger.(*)..").should().beFreeOfCycles();

    @ArchTest
    static final ArchRule commonStaysIndependent = noClasses()
            .that().resideInAPackage("com.pawledger.common..")
            .should().dependOnClassesThat().resideInAnyPackage(
                    "com.pawledger.config..",
                    "com.pawledger.security..",
                    "com.pawledger.user..",
                    "com.pawledger.animal..",
                    "com.pawledger.appointment..",
                    "com.pawledger.billing..",
                    "com.pawledger.medical..",
                    "com.pawledger.web.."
            );
}
