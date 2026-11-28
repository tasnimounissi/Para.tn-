package com.paratn.professional.utils;

import com.paratn.professional.models.AppointmentRequest;
import com.paratn.professional.models.AppointmentType;

/** Textes dérivés d'une demande (partagés par la carte de la liste et l'écran de détails). */
public final class RequestTexts {

    private RequestTexts() {
    }

    /** "Au cabinet" ou "À domicile (adresse)". */
    public static String location(AppointmentRequest r) {
        if (r.getAppointmentType() == AppointmentType.HOME) {
            String addr = r.getPatientAddress();
            return Validators.isNotBlank(addr) ? "À domicile (" + addr + ")" : "À domicile";
        }
        return "Au cabinet";
    }

    /** "Demain, 14 mai 2025 · Matin". */
    public static String dateAndPeriod(AppointmentRequest r) {
        return FrenchDates.relativeDay(r.getRequestedDate()) + " · " + FrenchDates.period(r.getPreferredPeriod());
    }

    /** Résumé de la contre-proposition, ou null s'il n'y en a pas. */
    public static String proposalSummary(AppointmentRequest r) {
        if (r.getProposalStatus() == null || r.getProposedDate() == null) return null;
        String when = FrenchDates.dateTime(r.getProposedDate());
        if (AppointmentRequest.PROPOSAL_ACCEPTED.equals(r.getProposalStatus())) {
            return "Le patient a accepté la proposition du " + when + ". Confirmez le rendez-vous.";
        }
        if (AppointmentRequest.PROPOSAL_DECLINED.equals(r.getProposalStatus())) {
            return "Le patient a refusé la proposition du " + when + ".";
        }
        return "Proposition envoyée pour le " + when + " — en attente de la réponse du patient.";
    }
}
