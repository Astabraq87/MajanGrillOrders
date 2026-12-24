package com.example.majangrill;

/**
 * Names of the values passed between activities with an Intent. Keeping them in
 * one file stops a spelling mistake in one activity from silently sending null
 * to another.
 */
public final class Keys {

    public static final String USER_ID = "user_id";
    public static final String USER_NAME = "user_name";
    public static final String USER_ROLE = "user_role";

    private Keys() {
    }
}
