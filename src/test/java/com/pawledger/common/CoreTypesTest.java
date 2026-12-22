package com.pawledger.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.pawledger.common.auth.AuthPrincipal;
import com.pawledger.common.error.ApiException;
import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.ErrorResponse;
import com.pawledger.common.error.FieldErrorResponse;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.common.geo.GeoCoordinates;
import com.pawledger.common.money.MoneyCalculator;
import com.pawledger.common.paging.PageRequestFactory;
import com.pawledger.common.paging.PageResponse;
import com.pawledger.common.text.CsvValues;
import com.pawledger.common.text.LikePatterns;
import com.pawledger.common.text.TextNormalizer;
import com.pawledger.common.time.InstantRange;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Sort;

class CoreTypesTest {

    private final TextNormalizer normalizer = new TextNormalizer();
    private final LikePatterns likePatterns = new LikePatterns();
    private final CsvValues csvValues = new CsvValues();
    private final PageRequestFactory pages = new PageRequestFactory();
    private final InstantRange ranges = new InstantRange();
    private final MoneyCalculator money = new MoneyCalculator();

    @Test
    void normalizesText() {
        assertNull(normalizer.blankToNull("  "));
        assertEquals("ada", normalizer.blankToNull(" ada "));
        assertEquals("ada@example.com", normalizer.email(" Ada@Example.com "));
        assertNull(normalizer.email(" "));
        assertEquals("CHECK_UP", normalizer.code(" check_up "));
        assertNull(normalizer.code(null));
        assertEquals("a b", normalizer.collapse(" a   b "));
        assertNull(normalizer.collapse(""));
    }

    @Test
    void escapesLikePatternsAndSplitsCsv() {
        assertEquals("%100\\%\\_a%", likePatterns.contains("100%_a"));
        assertNull(likePatterns.contains(" "));
        assertEquals(List.of("GET", "POST"), csvValues.split(" GET, ,POST "));
        assertEquals(List.of(), csvValues.split(" "));
    }

    @Test
    void checksCoordinatesAndMoney() {
        assertTrue(GeoCoordinates.validLatitude(new BigDecimal("38.7")));
        assertFalse(GeoCoordinates.validLatitude(new BigDecimal("91")));
        assertFalse(GeoCoordinates.validLatitude(null));
        assertTrue(GeoCoordinates.validLongitude(new BigDecimal("-9.1")));
        assertFalse(GeoCoordinates.validLongitude(new BigDecimal("181")));
        assertFalse(GeoCoordinates.validLongitude(null));
        assertEquals(new BigDecimal("90.00"), money.lineTotal(2, new BigDecimal("45")));
        assertEquals(new BigDecimal("3.00"), money.sum(List.of(new BigDecimal("1"), new BigDecimal("2"))));
    }

    @Test
    void buildsPagesAndRanges() {
        var page = pages.create(null, null, 0, 20, 100, null, null, Set.of("name"), "name", "ASC");
        assertEquals(0, page.getPageNumber());
        assertEquals(Sort.Direction.DESC, pages.directionOf("desc", "ASC"));
        assertThrows(ApiException.class, () -> pages.create(-1, 10, 0, 20, 100, "name", "ASC", Set.of("name"), "name", "ASC"));
        assertThrows(ApiException.class, () -> pages.directionOf("sideways", "ASC"));
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        ranges.require(from, from.plusSeconds(60), 1);
        assertThrows(ApiException.class, () -> ranges.require(from, from, 1));
        assertThrows(ApiException.class, () -> ranges.require(from, from.plusSeconds(3 * 24 * 3600), 1));
    }

    @Test
    void exposesErrorCodesAndResponses() {
        assertEquals("AUTH_FAILED", ErrorCode.AUTH_FAILED.code());
        ApiException bad = ApiException.badRequest(ErrorCode.VALIDATION_FAILED, List.of(new FieldViolation("email", ErrorCode.INVALID_EMAIL)));
        assertEquals(400, bad.status());
        assertEquals(1, bad.violations().size());
        assertEquals(401, ApiException.unauthorized(ErrorCode.AUTH_FAILED).status());
        assertEquals(403, ApiException.forbidden(ErrorCode.ACCESS_DENIED).status());
        assertEquals(404, ApiException.notFound(ErrorCode.USER_NOT_FOUND).status());
        assertEquals(409, ApiException.conflict(ErrorCode.EMAIL_ALREADY_USED).status());
        assertEquals(500, ApiException.internal(ErrorCode.INTERNAL_ERROR).status());
        assertEquals(503, ApiException.unavailable(ErrorCode.WEATHER_UNAVAILABLE).status());
        ErrorResponse response = new ErrorResponse(Instant.EPOCH, 400, "VALIDATION_FAILED", "Request validation failed", List.of());
        assertEquals(400, response.status());
        assertEquals("email", new FieldErrorResponse("email", "INVALID_EMAIL", "Email format is invalid").field());
        assertEquals(7L, new AuthPrincipal(7L, Set.of("ADMIN")).userId());
        assertEquals(1, new PageResponse<>(List.of("a"), 0, 1, 1, 1).totalPages());
    }
}
