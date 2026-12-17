package tn.esprit.applicationservice.client;

import feign.codec.DecodeException;
import tn.esprit.applicationservice.exception.RemoteResourceNotFoundException;
import tn.esprit.applicationservice.exception.RemoteServiceUnavailableException;

/**
 * Règle commune aux fallbacks : une erreur "métier" (404, JSON illisible) est renvoyée telle quelle ;
 * tout le reste (service arrêté, absent d'Eureka, timeout, circuit ouvert) devient un 503.
 */
final class RemoteFailures {

    private RemoteFailures() {
    }

    static RuntimeException translate(Throwable cause, String serviceLabel) {
        Throwable t = cause;
        while (t != null) {
            if (t instanceof RemoteResourceNotFoundException e) return e;
            if (t instanceof DecodeException e) return e;
            t = t.getCause() == t ? null : t.getCause();
        }
        return new RemoteServiceUnavailableException(
                "Service " + serviceLabel + " indisponible, réessayez plus tard.");
    }
}
