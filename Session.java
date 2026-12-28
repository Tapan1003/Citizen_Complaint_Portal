package Validation;

import model.Citizen;


public class Session {

    private Citizen currentCitizen;   // null when no citizen is logged in
    private boolean adminLoggedIn;

    public Citizen getCurrentCitizen() { return currentCitizen; }
    public void loginCitizen(Citizen c) { this.currentCitizen = c; }
    public void logoutCitizen() { this.currentCitizen = null; }

    public boolean isAdminLoggedIn() { return adminLoggedIn; }
    public void loginAdmin() { this.adminLoggedIn = true; }
    public void logoutAdmin() { this.adminLoggedIn = false; }
}
