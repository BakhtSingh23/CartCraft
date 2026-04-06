package com.cartcraft.session;

import com.cartcraft.model.User;

/**
 * SessionManager – in-memory singleton that holds the currently logged-in user.
 *
 * Used throughout the GUI layer to check who is logged in and what role they have.
 *
 * Usage:
 *   SessionManager.getInstance().login(user);
 *   User u = SessionManager.getInstance().getCurrentUser();
 *   SessionManager.getInstance().logout();
 */
public class SessionManager {

    private static SessionManager instance;
    private User currentUser;

    private SessionManager() {}

    /** Return the single instance (lazy-init). */
    public static SessionManager getInstance() {
        if (instance == null) instance = new SessionManager();
        return instance;
    }

    /** Store the logged-in user in the session. */
    public void login(User user) {
        this.currentUser = user;
    }

    /** Clear the session (logout). */
    public void logout() {
        this.currentUser = null;
    }

    /** Return the currently logged-in user, or null if not logged in. */
    public User getCurrentUser() {
        return currentUser;
    }

    /** Convenience: true if a user is currently logged in. */
    public boolean isLoggedIn() {
        return currentUser != null;
    }

    /** Convenience: true if the logged-in user has the ADMIN role. */
    public boolean isAdmin() {
        return isLoggedIn() && "ADMIN".equalsIgnoreCase(currentUser.getRole());
    }
}
