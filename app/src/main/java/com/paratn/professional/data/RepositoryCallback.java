package com.paratn.professional.data;

/**
 * Callback générique pour une opération asynchrone (une seule réponse).
 * Firebase travaille en arrière-plan : on ne peut pas "return" le résultat,
 * on appelle donc onSuccess() ou onError() quand la réponse arrive.
 *
 * @param <T> type du résultat
 */
public interface RepositoryCallback<T> {
    void onSuccess(T result);

    /** @param message message déjà traduit en français, affichable à l'utilisateur */
    void onError(String message);
}
