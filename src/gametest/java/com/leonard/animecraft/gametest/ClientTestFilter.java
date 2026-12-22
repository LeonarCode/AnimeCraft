package com.leonard.animecraft.gametest;

/** ANIMECRAFT_CLIENT_TEST=moon para isang client test lang ang patakbuhin habang gumagawa. Lahat kapag wala. */
final class ClientTestFilter {
    private ClientTestFilter() {
    }

    static boolean skips(String name) {
        String only = System.getenv("ANIMECRAFT_CLIENT_TEST");
        return only != null && !only.isBlank() && !only.equals(name);
    }
}
