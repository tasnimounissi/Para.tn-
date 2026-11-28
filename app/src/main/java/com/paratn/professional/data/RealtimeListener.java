package com.paratn.professional.data;

/**
 * Écouteur temps réel : onChanged() est appelé à CHAQUE modification des données
 * (contrairement à RepositoryCallback qui ne répond qu'une fois).
 *
 * @param <T> type des données reçues
 */
public interface RealtimeListener<T> {
    /**
     * @param data      données à jour
     * @param fromCache vrai si les données viennent du cache local (hors-ligne / chargement initial)
     */
    void onChanged(T data, boolean fromCache);

    void onError(String message);
}
