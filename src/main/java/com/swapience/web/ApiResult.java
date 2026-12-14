package com.swapience.web;

/**
 * What one API call produced: an HTTP status and a body.
 *
 * <p>Separating this from the HTTP server is what lets the API be tested without opening
 * a socket. {@link HttpApi} returns these and {@link WebServer} writes them out, so every
 * rule in the web layer is exercised by an ordinary unit test.</p>
 */
public final class ApiResult {

    /** The HTTP status code. */
    private final int status;

    /** The JSON body. */
    private final String body;

    private ApiResult(final int status, final String body) {
        this.status = status;
        this.body = body;
    }

    /**
     * A successful result.
     *
     * @param body the JSON body
     * @return the result, with status 200
     */
    public static ApiResult ok(final String body) {
        return new ApiResult(200, body);
    }

    /**
     * A successful result carrying one object.
     *
     * @param body the object
     * @return the result, with status 200
     */
    public static ApiResult ok(final Json body) {
        return new ApiResult(200, body.toString());
    }

    /**
     * A refusal the student caused, such as a short wallet or a taken slot.
     *
     * <p>400 rather than 500, because nothing is broken: the person asked for something
     * the rules do not allow, and the message is written for them to read.</p>
     *
     * @param message the message to show the student
     * @return the result, with status 400
     */
    public static ApiResult refused(final String message) {
        return new ApiResult(400, new Json().put("error", message).toString());
    }

    /**
     * A request from somebody who is not signed in.
     *
     * @return the result, with status 401
     */
    public static ApiResult needsSignIn() {
        return new ApiResult(401, new Json().put("error", "Sign in first.").toString());
    }

    /**
     * A request for something that does not exist.
     *
     * @param what what was being looked for
     * @return the result, with status 404
     */
    public static ApiResult notFound(final String what) {
        return new ApiResult(404, new Json().put("error", what + " was not found.").toString());
    }

    /**
     * Returns the HTTP status.
     *
     * @return the status code
     */
    public int getStatus() {
        return status;
    }

    /**
     * Returns the JSON body.
     *
     * @return the body
     */
    public String getBody() {
        return body;
    }

    /**
     * Reports whether this is a success.
     *
     * @return true when the status is 200
     */
    public boolean isOk() {
        return status == 200;
    }

    @Override
    public String toString() {
        return status + " " + body;
    }
}
