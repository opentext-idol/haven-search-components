package com.hp.autonomy.searchcomponents.idol.client;

/**
 * IDOL security info could not be retrieved.
 */
public class SecurityInfoRetrievalException extends Exception {

    public SecurityInfoRetrievalException(final String message) {
        super(message);
    }

    public SecurityInfoRetrievalException(final Throwable cause) {
        super(cause);
    }

    public SecurityInfoRetrievalException(final String message, final Throwable cause) {
        super(message, cause);
    }

}
