package com.swapience.entity;

import com.swapience.util.Validation;

/**
 * The details a student types on the registration or profile screen.
 *
 * <p>Carried as one object because {@code AuthController.register} and
 * {@code User.updateProfile} both take it in the approved design. Passing one object
 * rather than five separate strings also means adding a field later does not change
 * either signature.</p>
 */
public class ProfileData {

    /** The student's full name. */
    private final String fullName;

    /** The university address. */
    private final String email;

    /** The password typed on the form, never stored in this form. */
    private final char[] password;

    /** The semester the student is in. */
    private final int semester;

    /** The department the student belongs to. */
    private final String department;

    /**
     * Creates the details.
     *
     * @param fullName   the student's full name
     * @param email      the university address
     * @param password   the password typed on the form
     * @param semester   the semester the student is in
     * @param department the department the student belongs to
     */
    public ProfileData(final String fullName, final String email, final char[] password,
                       final int semester, final String department) {
        this.fullName = Validation.requireText(fullName, "Full name");
        this.email = Validation.requireText(email, "Email");
        this.password = password == null ? new char[0] : password.clone();
        this.semester = semester;
        this.department = department == null ? "" : department.trim();
    }

    /**
     * Returns the student's full name.
     *
     * @return the full name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Returns the university address.
     *
     * @return the email
     */
    public String getEmail() {
        return email;
    }

    /**
     * Returns a copy of the password, so the caller cannot clear the original.
     *
     * @return the password
     */
    public char[] getPassword() {
        return password.clone();
    }

    /**
     * Returns the semester the student is in.
     *
     * @return the semester
     */
    public int getSemester() {
        return semester;
    }

    /**
     * Returns the department the student belongs to.
     *
     * @return the department, never null
     */
    public String getDepartment() {
        return department;
    }
}
