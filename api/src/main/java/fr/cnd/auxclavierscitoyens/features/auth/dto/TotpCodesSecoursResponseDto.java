package fr.cnd.auxclavierscitoyens.features.auth.dto;

import java.util.List;

/**
 * Codes de secours à usage unique, affichés une seule fois.
 *
 * @param codesSecours codes en clair
 */
public record TotpCodesSecoursResponseDto(List<String> codesSecours) {
}
